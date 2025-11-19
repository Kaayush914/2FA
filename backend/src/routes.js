import express from 'express'
import bcrypt from 'bcryptjs'
import { pool } from './db.js'
import { evaluateDecision } from './decision.js'
import { generateOtp, hashOtp, verifyOtp } from './otp.js'
import { v4 as uuidv4 } from 'uuid'
import { signToken, requireAuth } from './auth.js'
import { sendEmailOtp, sendSmsOtp } from './notify.js'

export const router = express.Router()

router.post('/auth/signup', async (req, res) => {
  const { email, phone, password } = req.body
  if (!password || (!email && !phone)) return res.status(400).json({ error: 'invalid_input' })
  const salt = await bcrypt.genSalt(10)
  const hash = await bcrypt.hash(password, salt)
  try {
    const r = await pool.query(
      'insert into users(email, phone, password_hash) values($1,$2,$3) returning id',
      [email || null, phone || null, hash]
    )
    res.json({ userId: r.rows[0].id })
  } catch {
    res.status(400).json({ error: 'account_exists' })
  }
})

router.post('/auth/login', async (req, res) => {
  const { identifier, password, context } = req.body
  const { fingerprint, model, manufacturer, board, screen_resolution, storage_bytes, integrity, network_type, network_ssid } = context || {}
  if (!identifier || !password) return res.status(400).json({ error: 'invalid_input' })
  const u = await pool.query(
    'select * from users where email=$1 or phone=$1',
    [identifier]
  )
  const user = u.rows[0]
  if (!user) return res.status(404).json({ error: 'no_account' })
  if (user.blocked) return res.status(403).json({ error: 'user_blocked' })
  const ok = await bcrypt.compare(password, user.password_hash)
  if (!ok) return res.status(401).json({ error: 'invalid_credentials' })

  const d = await pool.query(
    'select * from devices where user_id=$1 and fingerprint=$2',
    [user.id, fingerprint]
  )
  const deviceRow = d.rows[0]
  if (deviceRow && deviceRow.blocked) return res.status(403).json({ error: 'device_blocked' })

  const { requireOtp, suspicious_reasons } = evaluateDecision({
    deviceRow,
    integrity,
    networkType: network_type,
    networkSsid: network_ssid
  })

  await pool.query(
    'insert into login_attempts(user_id, fingerprint, device_model, network_type, network_ssid, integrity, suspicious_reasons, require_otp, method) values($1,$2,$3,$4,$5,$6,$7,$8,$9)',
    [user.id, fingerprint, model, network_type, network_ssid, integrity || {}, JSON.stringify(suspicious_reasons), requireOtp, requireOtp ? 'otp' : 'trusted']
  )

  if (requireOtp) {
    const otp = generateOtp()
    const otpHash = await hashOtp(otp)
    const sessionId = uuidv4()
    const exp = new Date(Date.now() + 5 * 60 * 1000)
    await pool.query(
      'insert into otp_sessions(id, user_id, fingerprint, otp_hash, expires_at) values($1,$2,$3,$4,$5)',
      [sessionId, user.id, fingerprint, otpHash, exp]
    )
    let delivered = false
    if (user.email) delivered = await sendEmailOtp(user.email, otp)
    if (!delivered && user.phone) delivered = await sendSmsOtp(user.phone, otp)
    res.json({ requireOtp: true, otpSessionId: sessionId, devHint: process.env.NODE_ENV === 'development' ? otp : undefined })
  } else {
    const token = signToken(user.id)
    if (deviceRow) {
      await pool.query(
        'update devices set last_seen=now(), last_network_type=$1, last_network_ssid=$2 where id=$3',
        [network_type || null, network_ssid || null, deviceRow.id]
      )
    } else {
      await pool.query(
        'insert into devices(user_id, fingerprint, model, manufacturer, board, screen_resolution, storage_bytes, integrity, last_network_type, last_network_ssid, trusted) values($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11)',
        [user.id, fingerprint, model || null, manufacturer || null, board || null, screen_resolution || null, storage_bytes || null, integrity || {}, network_type || null, network_ssid || null, false]
      )
    }
    res.json({ requireOtp: false, token })
  }
})

router.post('/auth/verify-otp', async (req, res) => {
  const { otpSessionId, otp, trustDevice } = req.body
  const s = await pool.query('select * from otp_sessions where id=$1', [otpSessionId])
  const sess = s.rows[0]
  if (!sess) return res.status(404).json({ error: 'session_not_found' })
  if (sess.consumed) return res.status(400).json({ error: 'session_consumed' })
  if (new Date(sess.expires_at).getTime() < Date.now()) return res.status(400).json({ error: 'session_expired' })
  const ok = await verifyOtp(otp, sess.otp_hash)
  if (!ok) return res.status(401).json({ error: 'invalid_otp' })

  await pool.query('update otp_sessions set consumed=true where id=$1', [otpSessionId])

  const token = signToken(sess.user_id)

  if (trustDevice) {
    const d = await pool.query('select * from devices where user_id=$1 and fingerprint=$2', [sess.user_id, sess.fingerprint])
    const deviceRow = d.rows[0]
    const integritySafe = !(deviceRow?.integrity?.rooted || deviceRow?.integrity?.emulator || deviceRow?.integrity?.usb_debug || deviceRow?.integrity?.dev_mode)
    if (integritySafe) {
      await pool.query('update devices set trusted=true, last_seen=now() where user_id=$1 and fingerprint=$2', [sess.user_id, sess.fingerprint])
      const td = await pool.query('select id, last_seen from devices where user_id=$1 and trusted=true order by last_seen asc', [sess.user_id])
      if (td.rows.length > 3) {
        const toUntrust = td.rows[0]
        await pool.query('update devices set trusted=false where id=$1', [toUntrust.id])
      }
    }
  }

  res.json({ token })
})

router.get('/dashboard', requireAuth, async (req, res) => {
  const userId = req.userId
  const trustedCount = await pool.query('select count(*)::int as c from devices where user_id=$1 and trusted=true', [userId])
  const suspiciousCount = await pool.query("select count(*)::int as c from login_attempts where user_id=$1 and (suspicious_reasons::text <> '[]')", [userId])
  const lastLogin = await pool.query('select * from login_attempts where user_id=$1 order by created_at desc limit 1', [userId])
  const integrityInfo = await pool.query('select integrity from devices where user_id=$1 and trusted=true order by last_seen desc limit 1', [userId])
  res.json({
    trustedDevices: trustedCount.rows[0].c,
    suspiciousAttempts: suspiciousCount.rows[0].c,
    lastLogin: lastLogin.rows[0] || null,
    lastLoginNetworkType: lastLogin.rows[0]?.network_type || null,
    deviceIntegrityInfo: integrityInfo.rows[0]?.integrity || null
  })
})

router.get('/devices', requireAuth, async (req, res) => {
  const r = await pool.query('select fingerprint, model, manufacturer, trusted, blocked, last_seen, last_network_type, last_network_ssid from devices where user_id=$1 order by last_seen desc', [req.userId])
  res.json({ devices: r.rows })
})

router.post('/devices/block', requireAuth, async (req, res) => {
  const { fingerprint } = req.body
  await pool.query('update devices set blocked=true, trusted=false where user_id=$1 and fingerprint=$2', [req.userId, fingerprint])
  res.json({ ok: true })
})

router.post('/devices/unblock', requireAuth, async (req, res) => {
  const { fingerprint } = req.body
  await pool.query('update devices set blocked=false where user_id=$1 and fingerprint=$2', [req.userId, fingerprint])
  res.json({ ok: true })
})

router.get('/attempts', requireAuth, async (req, res) => {
  const r = await pool.query(
    'select fingerprint, device_model, network_type, network_ssid, suspicious_reasons, method, created_at from login_attempts where user_id=$1 order by created_at desc limit 100',
    [req.userId]
  )
  res.json({ attempts: r.rows })
})