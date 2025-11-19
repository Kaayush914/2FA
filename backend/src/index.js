import 'dotenv/config'
import express from 'express'
import helmet from 'helmet'
import cors from 'cors'
import rateLimit from 'express-rate-limit'
import { init } from './db.js'
import { router } from './routes.js'

const app = express()

app.use(helmet())
app.use(cors({ origin: '*', methods: ['GET','POST'], allowedHeaders: ['Content-Type','Authorization'] }))
app.use(express.json({ limit: '1mb' }))
app.use(rateLimit({ windowMs: 60_000, max: 100 }))

app.get('/health', (req, res) => res.json({ ok: true }))
app.use('/api', router)

const port = process.env.PORT ? Number(process.env.PORT) : 8080

init().then(() => {
  app.listen(port, () => {})
})