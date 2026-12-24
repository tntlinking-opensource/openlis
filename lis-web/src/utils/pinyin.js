import { pinyin } from 'pinyin-pro'

export function generatePinyinCode(value) {
  const text = String(value ?? '').trim()
  if (!text) return ''

  return pinyin(text, { toneType: 'none', type: 'array' })
    .map(item => String(item || '').charAt(0))
    .join('')
    .toLowerCase()
    .replace(/[^a-z0-9]/g, '')
}
