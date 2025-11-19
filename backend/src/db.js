import pg from 'pg'

const { PGHOST, PGUSER, PGPASSWORD, PGDATABASE, PGPORT, DATABASE_URL, PGSSL } = process.env

const useUrl = Boolean(DATABASE_URL)
const enableSsl = PGSSL === '1' || (useUrl && /supabase\.co/.test(DATABASE_URL))

export const pool = new pg.Pool(
  useUrl
    ? { connectionString: DATABASE_URL, ssl: enableSsl ? { rejectUnauthorized: false } : false }
    : { host: PGHOST, user: PGUSER, password: PGPASSWORD, database: PGDATABASE, port: PGPORT ? Number(PGPORT) : 5432, ssl: enableSsl ? { rejectUnauthorized: false } : false }
)

export async function init() {
  if (process.env.SKIP_DB === '1') return
  await pool.query(`
    create table if not exists users (
      id serial primary key,
      email text unique,
      phone text unique,
      password_hash text not null,
      blocked boolean default false,
      created_at timestamptz default now()
    );
    create table if not exists devices (
      id serial primary key,
      user_id integer references users(id) on delete cascade,
      fingerprint text not null,
      model text,
      manufacturer text,
      board text,
      screen_resolution text,
      storage_bytes bigint,
      integrity jsonb,
      last_network_type text,
      last_network_ssid text,
      trusted boolean default false,
      blocked boolean default false,
      last_seen timestamptz default now(),
      unique(user_id, fingerprint)
    );
    create table if not exists login_attempts (
      id serial primary key,
      user_id integer references users(id) on delete cascade,
      fingerprint text,
      device_model text,
      network_type text,
      network_ssid text,
      integrity jsonb,
      suspicious_reasons jsonb,
      require_otp boolean,
      method text,
      created_at timestamptz default now()
    );
    create table if not exists otp_sessions (
      id uuid primary key,
      user_id integer references users(id) on delete cascade,
      fingerprint text,
      otp_hash text not null,
      expires_at timestamptz not null,
      consumed boolean default false,
      created_at timestamptz default now()
    );
  `)
}