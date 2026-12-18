// 悬赏状态、难度等展示文案，与后端 CraftBounty 常量一致
export const STATUS = [
  { value: 'REVIEWING', label: '待审核', type: 'warning' },
  { value: 'OPEN', label: '待接单', type: 'primary' },
  { value: 'MAKING', label: '制作中', type: 'primary' },
  { value: 'ACCEPTING', label: '待验收', type: 'warning' },
  { value: 'APPEALING', label: '申诉中', type: 'danger' },
  { value: 'DONE', label: '已完成', type: 'success' },
  { value: 'REJECTED', label: '已拒绝', type: 'info' },
  { value: 'CANCELLED', label: '已取消', type: 'info' },
  { value: 'EXPIRED', label: '已过期', type: 'info' }
]
export const DIFFICULTY = { EASY: '入门', MEDIUM: '进阶', HARD: '高难' }
export const MATERIAL = { SELF: '接单人自备', PUBLISHER: '发布人提供' }
export const TAKE_MODE = { SELECT: '发布人选定', FIRST: '先到先得' }
export const APPEAL_TYPE = { MISMATCH: '成品不符', OVERDUE: '超时未交付', MATERIAL: '材料损坏或遗失', OTHER: '其他' }
export const RESULT = { CONTINUE: '继续履约', EXTEND: '延期', REFUND: '全额退回发布人', PAY: '全额结算给接单人', SPLIT: '按比例分配' }
export const DEPOSIT_KIND = { PRODUCT_IN: '成品寄存', PRODUCT_OUT: '验收交付', MATERIAL_IN: '材料寄存', MATERIAL_OUT: '材料领取' }
export const ROLE = { PUBLISHER: '发布人', TAKER: '接单人' }

export function statusMeta(value) { return STATUS.find(s => s.value === value) || { label: value, type: 'info' } }
export function imageList(images) { return images ? (Array.isArray(images) ? images : images.split(',')).filter(Boolean) : [] }
