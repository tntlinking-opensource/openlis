const STORAGE_KEY = 'lis_print_control_settings'

export const defaultPrintControlSettings = {
  enabled: true,
  controlUrl: 'http://127.0.0.1:18666'
}

export function getPrintControlSettings() {
  try {
    const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}')
    return { ...defaultPrintControlSettings, ...saved }
  } catch (error) {
    return { ...defaultPrintControlSettings }
  }
}

export function savePrintControlSettings(settings) {
  const next = { ...defaultPrintControlSettings, ...(settings || {}) }
  localStorage.setItem(STORAGE_KEY, JSON.stringify(next))
  return next
}

export async function checkPrintControl(controlUrl) {
  const settings = getPrintControlSettings()
  const baseUrl = trimUrl(controlUrl || settings.controlUrl)
  const response = await fetch(`${baseUrl}/health`, {
    method: 'GET',
    cache: 'no-store'
  })
  if (!response.ok) {
    throw new Error(`打印控件响应异常: ${response.status}`)
  }
  return response.json()
}

export async function fetchControlPrinters(controlUrl) {
  const settings = getPrintControlSettings()
  const baseUrl = trimUrl(controlUrl || settings.controlUrl)
  const response = await fetch(`${baseUrl}/printers`, {
    method: 'GET',
    cache: 'no-store'
  })
  if (!response.ok) {
    throw new Error(`获取打印机失败: ${response.status}`)
  }
  const data = await response.json()
  return Array.isArray(data?.printers) ? data.printers : []
}

export async function getPrintControlConfig(controlUrl) {
  const settings = getPrintControlSettings()
  const baseUrl = trimUrl(controlUrl || settings.controlUrl)
  const response = await fetch(`${baseUrl}/config`, {
    method: 'GET',
    cache: 'no-store'
  })
  if (!response.ok) {
    throw new Error(`读取打印控件配置失败: ${response.status}`)
  }
  const data = await response.json()
  return data?.config || {}
}

export async function fetchReportPdfForControl(reportId, sbDjid) {
  if (!reportId) {
    throw new Error('报告 ID 不能为空')
  }
  const query = sbDjid ? `?sbDjid=${encodeURIComponent(sbDjid)}` : ''
  const response = await fetch(`/api/report/sample/${reportId}/pdf${query}`, {
    method: 'GET',
    cache: 'no-store'
  })
  const data = await response.json().catch(() => ({}))
  if (!response.ok || !data?.success || !data?.pdf) {
    throw new Error(data?.message || `生成PDF失败: ${response.status}`)
  }
  return {
    pdf: data.pdf,
    templateId: Number(data.templateId || 0)
  }
}

export async function printPdfViaControl(pdfBase64, templateId) {
  const settings = getPrintControlSettings()
  if (!settings.enabled) {
    throw new Error('打印控件未启用')
  }
  const payload = { base64: pdfBase64 }
  const normalizedTemplateId = Number(templateId || 0)
  if (normalizedTemplateId > 0) {
    payload.templateId = normalizedTemplateId
  }
  const baseUrl = trimUrl(settings.controlUrl)
  const response = await fetch(`${baseUrl}/print`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(payload)
  })
  const data = await response.json().catch(() => ({}))
  if (!response.ok || data?.success === false) {
    throw new Error(data?.message || `打印失败: ${response.status}`)
  }
  return data
}

export async function printPdfUrlWithControlOrPreview(url, options = {}) {
  const response = await fetch(url, {
    method: 'GET',
    cache: 'no-store'
  })
  if (!response.ok) {
    const message = await readResponseMessage(response)
    throw new Error(message || `生成打印文件失败: ${response.status}`)
  }
  const blob = await response.blob()
  return printPdfBlobWithControlOrPreview(blob, options)
}

export async function printPdfBlobWithControlOrPreview(blob, options = {}) {
  if (!(blob instanceof Blob)) {
    throw new Error('PDF 内容无效')
  }
  const settings = getPrintControlSettings()
  if (settings.enabled) {
    let cancelPreview = false
    try {
      const controlConfig = await getPrintControlConfig(settings.controlUrl)
      cancelPreview = controlConfig.cancelPreview === true
    } catch (error) {
      console.warn('读取打印控件配置失败，使用浏览器打印预览', error)
    }
    if (cancelPreview) {
      await checkPrintControl(settings.controlUrl)
      const result = await printBlobViaControl(blob, options.templateId)
      return { direct: true, result }
    }
  }

  const objectUrl = URL.createObjectURL(blob)
  const printWindow = window.open(objectUrl, '_blank')
  if (!printWindow) {
    URL.revokeObjectURL(objectUrl)
    throw new Error('浏览器阻止了打印窗口，请允许弹出窗口后重试')
  }
  if (options.autoPrint !== false) {
    setTimeout(() => {
      try {
        printWindow.focus()
        printWindow.print()
      } catch (error) {
        // The PDF viewer may not expose print() in every browser.
      }
    }, 800)
  }
  setTimeout(() => URL.revokeObjectURL(objectUrl), 60000)
  return { direct: false, preview: true }
}

async function printBlobViaControl(blob, templateId) {
  const pdfBase64 = await blobToBase64(blob)
  return printPdfViaControl(pdfBase64, templateId)
}

function blobToBase64(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => {
      const result = String(reader.result || '')
      resolve(result.includes(',') ? result.split(',')[1] : result)
    }
    reader.onerror = () => reject(reader.error || new Error('读取 PDF 内容失败'))
    reader.readAsDataURL(blob)
  })
}

async function readResponseMessage(response) {
  const contentType = response.headers.get('content-type') || ''
  try {
    if (contentType.includes('application/json')) {
      const data = await response.json()
      return data?.message || ''
    }
    return await response.text()
  } catch (error) {
    return ''
  }
}

function trimUrl(value) {
  return String(value || defaultPrintControlSettings.controlUrl).replace(/\/+$/, '')
}
