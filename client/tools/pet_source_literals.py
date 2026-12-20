"""Read literal constructor parameters from source; never executes source code."""
import ast
import re


def end_bracket(text,start,left='(',right=')'):
    depth=0;quote=False;escape=False
    for i in range(start,len(text)):
        c=text[i]
        if quote:
            if escape:escape=False
            elif c=='\\':escape=True
            elif c=='"':quote=False
            continue
        if c=='"':quote=True
        elif c==left:depth+=1
        elif c==right:
            depth-=1
            if depth==0:return i
    raise ValueError('Unbalanced source block')


def condition(value,ident,values):
    expression=value.replace('&&',' and ').replace('||',' or ')
    expression=re.sub(r'!(?!=)',' not ',expression).strip()
    environment=dict(values)
    for name in ['elementID','m_elementID','text','text2']:environment[name]=str(ident)
    environment.update(true=True,false=False)
    def read(node):
        if isinstance(node,ast.Constant):return node.value
        if isinstance(node,ast.Name) and node.id in environment:return environment[node.id]
        if isinstance(node,ast.UnaryOp) and isinstance(node.op,ast.Not):return not read(node.operand)
        if isinstance(node,ast.BoolOp):
            parts=[read(v) for v in node.values]
            return all(parts) if isinstance(node.op,ast.And) else any(parts)
        if isinstance(node,ast.Compare) and len(node.ops)==1:
            a,b=read(node.left),read(node.comparators[0]);op=node.ops[0]
            if isinstance(op,ast.Eq):return a==b
            if isinstance(op,ast.NotEq):return a!=b
            if isinstance(op,ast.Gt):return a>b
            if isinstance(op,ast.GtE):return a>=b
            if isinstance(op,ast.Lt):return a<b
            if isinstance(op,ast.LtE):return a<=b
        raise ValueError('Nonliteral source expression')
    try:return bool(read(ast.parse(expression,mode='eval').body))
    except (ValueError,SyntaxError,TypeError):return None


def constructor(text,kind,ident,values):
    signature=re.search(r'public '+re.escape(kind)+r'\([^)]*\)',text)
    if not signature:return values
    start=text.index('{',signature.end());end=end_bracket(text,start,'{','}')
    body=text[start+1:end]
    def walk(block):
        pos=0
        while pos<len(block):
            token=re.search(r'\b(if|switch)\s*\(|\b(m_\w+)\s*=\s*(-?\d+(?:\.\d+)?|true|false)\s*;',block[pos:])
            if not token:break
            at=pos+token.start();pos+=token.end()
            if token[2]:
                v=token[3];values[token[2]]=True if v=='true' else False if v=='false' else float(v)
                continue
            opening=block.index('(',at);closing=end_bracket(block,opening)
            beginning=closing+1
            while beginning<len(block) and block[beginning].isspace():beginning+=1
            if beginning>=len(block) or block[beginning]!='{':
                pos=closing+1;continue
            ending=end_bracket(block,beginning,'{','}')
            if token[1]=='switch':
                # The caller already handles exact switch case labels.
                pos=ending+1;continue
            verdict=condition(block[opening+1:closing],ident,values)
            if verdict is True:walk(block[beginning+1:ending])
            pos=ending+1
            while pos<len(block) and block[pos].isspace():pos+=1
            if block.startswith('else',pos):
                pos+=4
                while pos<len(block) and block[pos].isspace():pos+=1
                if pos<len(block) and block[pos]=='{':
                    ending=end_bracket(block,pos,'{','}')
                    if verdict is False:walk(block[pos+1:ending])
                    pos=ending+1
    walk(body)
    return values
