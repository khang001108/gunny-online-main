"""Cooperative TinyGC using the serialized JCGO mutator gate.

Gate releases save ARM registers and the live stack boundary. Every collector
entry takes that same recursive gate before its allocation lock. No OS thread
context is required; an unparked other mutator remains a fatal invariant error.
"""
from pathlib import Path
import re

from build_cache import write_text

def replace_function(s,name,body):
    begin=s.index('{',s.index(name+'('));end=begin+1;depth=1
    while depth:
        if s[end]=='{':depth+=1
        elif s[end]=='}':depth-=1
        end+=1
    return s[:begin]+'{\n'+body+'\n}'+s[end:]

def generate_runtime(include:Path,work:Path):
    s=(include/'jcgortl.c').read_text()
    s=s.replace('#ifdef JCGO_VER','''#ifdef JCGO_VER
#ifdef JCGO_PARALLEL
#error Cooperative collector requires the serialized JCGO scheduler
#endif
extern void gunny_runtime_lock(void);
extern void gunny_runtime_unlock(void);
extern void gunny_gc_park(void);
extern void gunny_gc_unpark(void);
''',1)
    changed=write_text(work/'jcgortl.c',s,encoding='ascii')
    replacements=[
        ('JCGO_MUTEX_LOCK(&jcgo_nonParallelMutex)','(gunny_runtime_lock(), gunny_gc_unpark(), 0)'),
        ('JCGO_MUTEX_UNLOCK(&jcgo_nonParallelMutex)','(gunny_gc_park(), gunny_runtime_unlock(), 0)')]
    counts=[0,0]
    # Thread.start/sleep, finalizer waits and JNI attach also use the scheduler
    # gate. Patching only jcgothrd.c leaves them waiting on a different mutex.
    for path in include.glob('*.c'):
        s=path.read_text()
        if 'jcgo_nonParallelMutex' not in s:continue
        if path.name=='jcgothrd.c':
            s=s.replace('#include "jcgothrd.h"','''#include "jcgothrd.h"
extern int gunny_thread_create(pthread_t*,void*(*)(void*),void*,unsigned);
#undef JCGO_THREAD_CREATE
#define JCGO_THREAD_CREATE(p,r,s,a) gunny_thread_create(p,r,a,s)
#undef JCGO_THREAD_DETACH
#define JCGO_THREAD_DETACH(p) 0
''',1)
            # Detach uses the TCB. Do it while its mutator still owns the
            # gate/root; after unregister/unlock another thread may collect it.
            old=''' jcgo_threadDetachTCB((struct jcgo_tcb_s *)param);
 (void)JCGO_THREAD_DETACH(&((struct jcgo_tcb_s *)param)->thrhandle);
 (void)JCGO_THREADT_CLEAR(&((struct jcgo_tcb_s *)param)->thrhandle);'''
            new=''' (void)JCGO_THREAD_DETACH(&((struct jcgo_tcb_s *)param)->thrhandle);
 (void)JCGO_THREADT_CLEAR(&((struct jcgo_tcb_s *)param)->thrhandle);
 jcgo_threadDetachTCB((struct jcgo_tcb_s *)param);'''
            if s.count(old)!=1:raise ValueError('Unexpected JCGO thread teardown')
            s=s.replace(old,new)
        for i,(old,new) in enumerate(replacements):
            counts[i]+=s.count(old);s=s.replace(old,new)
        if re.search(r'JCGO_MUTEX_(?:UNLOCK|LOCK)\([^;]*jcgo_nonParallelMutex',s):
            raise ValueError('Unadapted scheduler gate in '+path.name)
        changed=write_text(work/path.name,s,encoding='ascii') or changed
    if counts!=[15,15]:raise ValueError('Unexpected pinned JCGO scheduler gates: '+str(counts))
    return changed

def generate(source:Path,output:Path):
    s=source.read_text()
    s=s.replace('#include <setjmp.h>','#include <setjmp.h>\nextern void gunny_runtime_lock(void);\nextern void gunny_runtime_unlock(void);\nextern void gunny_gc_violation(void);\nextern void gunny_gc_double_park(void);\nextern void gunny_gc_abort(void);\n#define GC_FATAL_ABORT gunny_gc_abort()')
    s=s.replace(' GC_THREAD_ID_T thread_id;\n',' GC_THREAD_ID_T thread_id;\n unsigned gunny_regs[14];int gunny_parked;\n',1)
    begin=s.index('GC_STATIC void GC_CLIBDECL GC_suspend_handler(int sig)\n{')
    end=s.index('\n#endif /* ! GC_WIN32_THREADS */',begin)
    s=s[:begin]+s[end:]
    s=s.replace('GC_STATIC void GC_CLIBDECL GC_suspend_handler(int sig);','')
    s=s.replace(' (void)signal(GC_SIG_SUSPEND, GC_suspend_handler);',' /* Serialized mutators do not use POSIX suspension signals. */')
    s=replace_function(s,'GC_mutator_suspend',''' struct GC_stkroot_s* r;
 GC_word addr=(GC_word)gcdata->stkroot_htable.hroots-sizeof(GC_word);
 for(;;){while(*(void**)(addr+=sizeof(GC_word))==NULL){}
 r=*(struct GC_stkroot_s**)addr;if((GC_word)r==~(GC_word)0)break;
 for(;r;r=r->next)if(r!=gcdata->cur_stack&&!r->inactive){gunny_gc_violation();GC_FATAL_ABORT;}
 }''')
    s=replace_function(s,'GC_mutator_resume',' GC_noop1((GC_word)gcdata);')
    marker=' if ((cur_stack = gcdata->cur_stack) == NULL ||\n     gcdata->stkroot_htable.count > (GC_word)1)'
    if s.count(marker)!=1:raise ValueError('Unexpected TinyGC stack scan')
    s=s.replace(marker,''' cur_stack=gcdata->cur_stack;
 if(cur_stack&&cur_stack->gunny_parked)
  GC_scan_region(gcdata,(GC_word)cur_stack->gunny_regs,(GC_word)(cur_stack->gunny_regs+14),1);
'''+marker)
    s=s.replace('     GC_stack_scan_frames(gcdata, stkroot->begin_addr, stkroot->end_addr,','''     if(stkroot->gunny_parked)
      GC_scan_region(gcdata,(GC_word)stkroot->gunny_regs,(GC_word)(stkroot->gunny_regs+14),1);
     GC_stack_scan_frames(gcdata, stkroot->begin_addr, stkroot->end_addr,''')
    s=s.replace(' new_stkroot->suspend_ack = 0;',' new_stkroot->suspend_ack = 0;\n new_stkroot->gunny_parked=0;\n memset(new_stkroot->gunny_regs,0,sizeof(new_stkroot->gunny_regs));')
    marker=' GC_word new_log2_size;\n if ('
    if s.count(marker)!=1:raise ValueError('Unexpected TinyGC allocation gate')
    s=s.replace(marker,' GC_word new_log2_size;\n gunny_runtime_lock();\n if (')
    s=s.replace(' if (pthread_mutex_unlock(&GC_allocate_ml))\n  GC_FATAL_ABORT;',' if (pthread_mutex_unlock(&GC_allocate_ml))\n  GC_FATAL_ABORT;\n gunny_runtime_unlock();')
    s+='''
/* The runtime gate is owned. Never allocate/register while parking: detached
   threads must not be registered again just before their launcher returns. */
static struct GC_stkroot_s* gunny_current_root(void){
 struct GC_gcdata_s* d=GC_gcdata_global;struct GC_stkroot_s* r;pthread_t id;
 if(!d)return NULL;id=pthread_self();
 r=d->stkroot_htable.hroots[GC_HASH_INDEX((GC_word)id,d->stkroot_htable.seed,d->stkroot_htable.log2_size)];
 while(r&&r->thread_id!=id)r=r->next;return r;
}
void gunny_gc_park_impl(const unsigned* regs,unsigned sp){
 struct GC_stkroot_s* r=gunny_current_root();if(!r)return;
 if(r->gunny_parked){gunny_gc_double_park();GC_FATAL_ABORT;}
 memcpy(r->gunny_regs,regs,sizeof(r->gunny_regs));r->begin_addr=sp;
 r->gunny_parked=1;r->inactive=1;
}
void gunny_gc_unpark(void){
 struct GC_stkroot_s* r=gunny_current_root();if(!r)return;
 r->inactive=0;r->gunny_parked=0;memset(r->gunny_regs,0,sizeof(r->gunny_regs));
}
'''
    if re.search(r'pthread_kill\(|\bsignal\(',re.sub(r'/\*.*?\*/','',s,flags=re.S)):raise ValueError('Unadapted TinyGC signal code')
    write_text(output,s,encoding='ascii')
