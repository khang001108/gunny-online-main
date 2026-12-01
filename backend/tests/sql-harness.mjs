import {readFileSync} from 'node:fs';
export const masterSql=()=>readFileSync(new URL('../../supabase/GUNNY-ALL.sql',import.meta.url),'utf8');
export async function supabaseFixture(db){await db.exec(`create role anon;create role authenticated;create role service_role;create schema auth;
create table auth.users(id uuid primary key,email text,encrypted_password text default '',raw_app_meta_data jsonb default '{}',raw_user_meta_data jsonb default '{}',updated_at timestamptz default now(),created_at timestamptz default now(),last_sign_in_at timestamptz,confirmed_at timestamptz,email_confirmed_at timestamptz);
create function auth.uid() returns uuid language sql as $$select null::uuid$$;`);}
export async function snapshot(db){const tables=(await db.query("select tablename from pg_tables where schemaname='public' order by 1")).rows;const result={};for(const {tablename} of tables)result[tablename]=(await db.query(`select to_jsonb(t) row from public."${tablename}" t order by to_jsonb(t)::text`)).rows;result.auth=(await db.query('select * from auth.users order by id')).rows;return result;}
