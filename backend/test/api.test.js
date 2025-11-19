import { test, before, after } from 'node:test'
import assert from 'node:assert/strict'
import { spawn } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const PORT = process.env.TEST_PORT ? Number(process.env.TEST_PORT) : 9090

function envReady() {
  return Boolean(process.env.DATABASE_URL || (process.env.PGHOST && process.env.PGUSER && process.env.PGPASSWORD && process.env.PGDATABASE))
}

let proc

async function waitForHealth(ms = 10000) {
  const deadline = Date.now() + ms
  let lastErr
  while (Date.now() < deadline) {
    try {
      const r = await fetch(`http://localhost:${PORT}/health`)
      if (r.ok) {
        const j = await r.json()
        if (j.ok) return
      }
    } catch (e) {
      lastErr = e
    }
    await new Promise(res => setTimeout(res, 300))
  }
  throw lastErr || new Error('health_timeout')
}

before(async () => {
  if (!envReady()) {
    throw new Error('Database env not set. Set DATABASE_URL or PGHOST/PGUSER/PGPASSWORD/PGDATABASE')
  }
  const env = { ...process.env, PORT: String(PORT), NODE_ENV: 'development', JWT_SECRET: process.env.JWT_SECRET || 'devsecret', PGSSL: process.env.PGSSL || '0' }
  const cwd = fileURLToPath(new URL('..', import.meta.url))
  proc = spawn(process.execPath, ['src/index.js'], { cwd, env, stdio: 'inherit' })
  await waitForHealth(15000)
})

after(() => {
  if (proc && !proc.killed) proc.kill()
})

test('health', async () => {
  const r = await fetch(`http://localhost:${PORT}/health`)
  assert.equal(r.status, 200)
  const j = await r.json()
  assert.equal(j.ok, true)
})

test('signup, login, verify-otp, dashboard', async () => {
  const email = `user_${Date.now()}@example.com`
  const signup = await fetch(`http://localhost:${PORT}/api/auth/signup`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email, password: 'password123' }) })
  assert.equal(signup.status, 200)
  const su = await signup.json()
  assert.ok(su.userId)

  const ctx = { fingerprint: 'fp_test', model: 'win', network_type: 'wifi', network_ssid: 'home', integrity: { rooted: false, emulator: false, usb_debug: false, dev_mode: false } }
  const login = await fetch(`http://localhost:${PORT}/api/auth/login`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ identifier: email, password: 'password123', context: ctx }) })
  assert.equal(login.status, 200)
  const li = await login.json()
  assert.equal(li.requireOtp, true)
  assert.ok(li.otpSessionId)
  assert.ok(li.devHint)

  const verify = await fetch(`http://localhost:${PORT}/api/auth/verify-otp`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ otpSessionId: li.otpSessionId, otp: li.devHint, trustDevice: true }) })
  assert.equal(verify.status, 200)
  const vj = await verify.json()
  assert.ok(vj.token)

  const dash = await fetch(`http://localhost:${PORT}/api/dashboard`, { headers: { Authorization: `Bearer ${vj.token}` } })
  assert.equal(dash.status, 200)
  const dj = await dash.json()
  assert.ok('trustedDevices' in dj)
  assert.ok('suspiciousAttempts' in dj)

  const devices = await fetch(`http://localhost:${PORT}/api/devices`, { headers: { Authorization: `Bearer ${vj.token}` } })
  assert.equal(devices.status, 200)
  const dv = await devices.json()
  assert.ok(Array.isArray(dv.devices))

  const attempts = await fetch(`http://localhost:${PORT}/api/attempts`, { headers: { Authorization: `Bearer ${vj.token}` } })
  assert.equal(attempts.status, 200)
  const at = await attempts.json()
  assert.ok(Array.isArray(at.attempts))
})