// 结算支付渠道
export const CHANNELS = [
  { value: 'STORED', label: '储值' },
  { value: 'MEITUAN', label: '美团' },
  { value: 'DOUYIN', label: '抖音' },
  { value: 'ONSITE', label: '现场支付' }
]

export function channelLabel(value) {
  return CHANNELS.find(c => c.value === value)?.label || value || '—'
}
