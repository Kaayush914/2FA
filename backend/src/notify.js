import nodemailer from 'nodemailer'
import twilio from 'twilio'

function hasEmailEnv() {
  return process.env.SMTP_HOST && process.env.SMTP_PORT && process.env.SMTP_USER && process.env.SMTP_PASS && process.env.SMTP_FROM
}

function hasTwilioEnv() {
  return process.env.TWILIO_ACCOUNT_SID && process.env.TWILIO_AUTH_TOKEN && process.env.TWILIO_FROM
}

export async function sendEmailOtp(to, otp) {
  if (!hasEmailEnv()) return false
  const t = nodemailer.createTransport({
    host: process.env.SMTP_HOST,
    port: Number(process.env.SMTP_PORT),
    secure: Number(process.env.SMTP_PORT) === 465,
    auth: { user: process.env.SMTP_USER, pass: process.env.SMTP_PASS }
  })
  const subject = 'Your Login OTP'
  const text = `Your one-time code is ${otp}. It expires in 5 minutes.`
  try {
    await t.sendMail({ from: process.env.SMTP_FROM, to, subject, text })
    return true
  } catch {
    return false
  }
}

export async function sendSmsOtp(to, otp) {
  if (!hasTwilioEnv()) return false
  const client = twilio(process.env.TWILIO_ACCOUNT_SID, process.env.TWILIO_AUTH_TOKEN)
  const body = `Your code: ${otp}. Valid for 5 minutes.`
  try {
    await client.messages.create({ to, from: process.env.TWILIO_FROM, body })
    return true
  } catch {
    return false
  }
}