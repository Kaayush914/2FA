import jwt from 'jsonwebtoken'

export function signToken(userId) {
  return jwt.sign({ sub: userId }, process.env.JWT_SECRET, { expiresIn: '7d' })
}

export function requireAuth(req, res, next) {
  const h = req.headers.authorization || ''
  const t = h.startsWith('Bearer ') ? h.slice(7) : null
  if (!t) return res.status(401).json({ error: 'unauthorized' })
  try {
    const data = jwt.verify(t, process.env.JWT_SECRET)
    req.userId = data.sub
    next()
  } catch {
    res.status(401).json({ error: 'unauthorized' })
  }
}