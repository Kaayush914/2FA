export function evaluateDecision({ deviceRow, integrity, networkType, networkSsid }) {
  const suspicious = []
  let requireOtp = false

  if (!deviceRow || !deviceRow.trusted) {
    requireOtp = true
    suspicious.push('new_fingerprint')
  }

  if (integrity?.rooted || integrity?.emulator || integrity?.usb_debug || integrity?.dev_mode) {
    requireOtp = true
    suspicious.push('suspicious_integrity')
  }

  if (deviceRow) {
    if (deviceRow.last_network_type && deviceRow.last_network_type !== networkType) {
      requireOtp = true
      suspicious.push('network_type_changed')
    }
    if (networkType === 'wifi') {
      if (deviceRow.last_network_ssid && deviceRow.last_network_ssid !== networkSsid) {
        requireOtp = true
        suspicious.push('wifi_ssid_changed')
      }
    }
  } else {
    if (networkType === 'wifi') {
      suspicious.push('unknown_device_wifi')
    }
  }

  return { requireOtp, suspicious_reasons: suspicious }
}