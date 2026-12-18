<template>
  <el-dialog :model-value="modelValue" :title="`结束台位 · ${preview?.seatName || ''}`" width="560px" append-to-body destroy-on-close @update:model-value="emit('update:modelValue', $event)">
    <div v-loading="loading">
      <template v-if="preview">
        <el-descriptions :column="2" border size="small" class="mb16">
          <el-descriptions-item label="开台时间">{{ preview.openTime }}</el-descriptions-item>
          <el-descriptions-item label="实际时长"><strong>{{ minutesText(preview.actualMinutes) }}</strong></el-descriptions-item>
          <el-descriptions-item label="业务类型">{{ isNail ? '美甲（手动选择套餐）' : '拼豆（按时长匹配）' }}</el-descriptions-item>
          <el-descriptions-item label="匹配规则">最短 {{ preview.minMinutes }} 分钟 · 宽限 {{ preview.graceMinutes }} 分钟</el-descriptions-item>
        </el-descriptions>

        <el-form label-width="80px" label-position="left">
          <el-form-item label="会员">
            <member-picker v-model="member" :readonly="!!preview.member" :settle-seat-id="seatId" style="width:100%" />
          </el-form-item>

          <template v-if="member">
            <el-form-item v-if="!isNail" label="系统匹配">
              <el-tag v-if="preview.matchedPackage" type="success">{{ packageText(preview.matchedPackage) }}</el-tag>
              <el-tag v-else type="info">{{ preview.actualMinutes < preview.minMinutes ? '低于最短计分时长，不发积分' : '没有可匹配的套餐' }}</el-tag>
            </el-form-item>
            <el-form-item :label="isNail ? '美甲套餐' : '最终套餐'">
              <el-select v-if="isNail" v-model="selectedIds" multiple placeholder="选择本次服务的套餐，可多选" style="width:100%">
                <el-option v-for="p in preview.packages" :key="p.packageId" :label="packageText(p)" :value="p.packageId" />
              </el-select>
              <el-select v-else v-model="beadId" clearable :disabled="!canChange" :placeholder="canChange ? '与系统匹配一致时无需改选' : '当前账号没有改选套餐的权限'" style="width:100%">
                <el-option v-for="p in preview.packages" :key="p.packageId" :label="packageText(p)" :value="p.packageId" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="changed" label="改选原因" required>
              <el-select v-model="changeReason" filterable allow-create default-first-option placeholder="选择或输入原因" style="width:100%">
                <el-option v-for="r in REASONS" :key="r" :label="r" :value="r" />
              </el-select>
            </el-form-item>
          </template>

          <el-form-item label="支付渠道" required>
            <el-radio-group v-model="payChannel">
              <el-radio-button v-for="c in CHANNELS" :key="c.value" :value="c.value" :disabled="c.value === 'STORED' && !storedAllowed">{{ c.label }}</el-radio-button>
            </el-radio-group>
            <div v-if="member" class="form-tip">会员可用余额 ¥{{ Number(member.balance || 0).toFixed(2) }}<template v-if="!storedAllowed">，{{ storedTip }}</template></div>
            <div v-if="payChannel === 'STORED' && isMixed" class="mixed-tip">
              余额不足全额支付，将采用 <strong>混合支付</strong>：扣余额 <strong>¥{{ mixedDeduct.toFixed(2) }}</strong> + 现场补差价 <strong>¥{{ mixedCash.toFixed(2) }}</strong>
            </div>
            <div class="form-tip">储值扣款需要顾客出示会员码，按赠送金 → 返利金 → 本金的顺序扣款。美团 / 抖音客人请先在平台商家端核销团购券</div>
          </el-form-item>
          <el-form-item v-if="needCode" label="会员码" required>
            <el-input ref="codeRef" v-model="memberCode" placeholder="请顾客出示会员码，扫码后直接结算" clearable @keyup.enter="submit" />
          </el-form-item>
          <el-form-item label="备注"><el-input v-model="remark" maxlength="200" /></el-form-item>
        </el-form>

        <div class="summary">
          <span>储值价合计 <strong>¥{{ totalPrice.toFixed(2) }}</strong></span>
          <span>发放积分 <strong>{{ totalPoints }}</strong></span>
        </div>
      </template>
    </div>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="danger" :loading="submitting" :disabled="!preview" @click="submit">结束并结算</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import MemberPicker from './MemberPicker.vue'
import { previewSettle, submitSettle } from '@/api/craft/settle'
import { CHANNELS } from '../../settle/channel'
import { checkPermi } from '@/utils/permission'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  seatId: { type: Number, default: null }
})
const emit = defineEmits(['update:modelValue', 'settled'])
const { proxy } = getCurrentInstance()

const REASONS = ['客人购买的平台团购为其他套餐', '客人提前离店', '开台时间记录有误', '其他']
/** 会员码：18 位纯数字，以 9 开头 */
const MEMBER_CODE = /^9\d{17}$/
/** 储值扣款、改选套餐是单独授权的按钮权限，没有授权的账号只能用其他渠道、按系统匹配的套餐结算 */
const canStored = checkPermi(['craft:settle:stored'])
const canChange = checkPermi(['craft:settle:change'])
const loading = ref(false)
const submitting = ref(false)
const preview = ref(null)
const member = ref(null)
const beadId = ref(null)
const selectedIds = ref([])
const changeReason = ref('')
const payChannel = ref('')
const remark = ref('')
const memberCode = ref('')
const noCodeFailed = ref(false)
const codeRef = ref()

const isNail = computed(() => preview.value?.bizType === 'NAIL')
const changed = computed(() => !isNail.value && beadId.value != null && beadId.value !== preview.value?.matchedPackage?.packageId)
/** 与后端一致：未关联会员不计分；拼豆未改选时采用系统匹配；美甲按所选套餐合计 */
const finalPackages = computed(() => {
  if (!preview.value || !member.value) return []
  if (isNail.value) return preview.value.packages.filter(p => selectedIds.value.includes(p.packageId))
  if (changed.value) return preview.value.packages.filter(p => p.packageId === beadId.value)
  return preview.value.matchedPackage ? [preview.value.matchedPackage] : []
})
const totalPrice = computed(() => finalPackages.value.reduce((sum, p) => sum + Number(p.storedPrice), 0))
const totalPoints = computed(() => finalPackages.value.reduce((sum, p) => sum + p.points, 0))
/** 储值支付：必须关联会员、匹配到套餐、余额大于 0；余额不足时自动切换为混合支付（余额 + 现场补差价） */
const memberBalance = computed(() => Number(member.value?.balance || 0))
const isMixed = computed(() => !!member.value && finalPackages.value.length > 0 && memberBalance.value > 0 && memberBalance.value < totalPrice.value)
const mixedDeduct = computed(() => Math.min(memberBalance.value, totalPrice.value))
const mixedCash = computed(() => Math.max(0, Number((totalPrice.value - mixedDeduct.value).toFixed(2))))
const storedTip = computed(() => {
  if (!member.value) return '储值支付必须关联会员'
  if (!canStored) return '当前账号没有储值扣款的权限'
  if (member.value.phoneBound === false) return '会员未绑定手机号，不能使用余额'
  if (!finalPackages.value.length) return '未匹配到套餐，不能用储值支付'
  if (memberBalance.value <= 0) return '可用余额为 0，不能用储值支付'
  return ''
})
const storedAllowed = computed(() => !storedTip.value)
watch(storedAllowed, ok => { if (!ok && payChannel.value === 'STORED') payChannel.value = '' })
/** 储值扣款要有顾客出示会员码的证明：本窗口刚用会员码识别的会员凭扫码凭证结算，凭证失效或其他情况都要现扫会员码 */
const needCode = computed(() => payChannel.value === 'STORED' && !(member.value?.codeVerified === true && !noCodeFailed.value))
watch(needCode, need => {
  if (need) nextTick(() => codeRef.value?.focus())
  else memberCode.value = ''
})

function minutesText(minutes) { return minutes >= 60 ? `${Math.floor(minutes / 60)} 小时 ${minutes % 60} 分` : `${minutes} 分钟` }
function packageText(p) { return `${p.packageName} · ¥${Number(p.storedPrice).toFixed(2)} · ${p.points} 积分` }

watch(() => props.modelValue, async visible => {
  if (!visible) return
  preview.value = null
  member.value = null
  beadId.value = null
  selectedIds.value = []
  changeReason.value = ''
  payChannel.value = ''
  remark.value = ''
  memberCode.value = ''
  noCodeFailed.value = false
  loading.value = true
  try {
    const res = await previewSettle(props.seatId)
    preview.value = res.data
    member.value = res.data.member || null
  } catch {
    emit('update:modelValue', false)
  } finally {
    loading.value = false
  }
})

async function submit() {
  if (submitting.value) return
  if (!payChannel.value) return proxy.$modal.msgWarning('请选择支付渠道')
  if (member.value && isNail.value && !selectedIds.value.length) return proxy.$modal.msgWarning('请选择美甲套餐')
  if (changed.value && !changeReason.value?.trim()) return proxy.$modal.msgWarning('改选套餐必须填写原因')
  const code = needCode.value ? memberCode.value.trim() : undefined
  if (needCode.value && !code) {
    codeRef.value?.focus()
    return proxy.$modal.msgWarning('储值扣款请扫顾客的会员码')
  }
  if (code && !MEMBER_CODE.test(code)) {
    codeRef.value?.focus()
    codeRef.value?.select()
    return proxy.$modal.msgWarning('这不是会员码，请扫顾客小程序里的会员码')
  }
  if (!member.value) {
    try { await proxy.$modal.confirm('未关联会员，本次结算不发积分。确定继续吗？') } catch { return }
  }
  if (payChannel.value === 'STORED' && isMixed.value) {
    try { await proxy.$modal.confirm(`本次采用混合支付：扣会员余额 ¥${mixedDeduct.value.toFixed(2)}，请现场另收差价 ¥${mixedCash.value.toFixed(2)}。确定结算吗？`) } catch { return }
  }
  const noCodeStored = payChannel.value === 'STORED' && !code
  submitting.value = true
  try {
    const packageIds = !member.value ? [] : isNail.value ? selectedIds.value : (changed.value ? [beadId.value] : [])
    const res = await submitSettle({
      seatId: props.seatId,
      sessionId: preview.value.sessionId,
      memberId: member.value?.memberId,
      packageIds,
      changeReason: changed.value ? changeReason.value.trim() : undefined,
      payChannel: payChannel.value,
      allowMixed: payChannel.value === 'STORED' && isMixed.value ? true : undefined,
      memberCode: code,
      remark: remark.value || undefined
    })
    const parts = []
    if (Number(res.data.deductAmount) > 0) parts.push(`扣余额 ¥${Number(res.data.deductAmount).toFixed(2)}`)
    if (Number(res.data.cashAmount) > 0) parts.push(`现场补差 ¥${Number(res.data.cashAmount).toFixed(2)}`)
    if (res.data.points) parts.push(`发放 ${res.data.points} 积分`)
    proxy.$modal.msgSuccess(parts.length ? `结算完成，${parts.join('，')}` : '结算完成')
    emit('update:modelValue', false)
    emit('settled', res.data)
  } catch (e) {
    memberCode.value = ''
    // 没带码被拒绝、且报错是要求出示会员码：扫码凭证已经没了（过期或用掉），之后改成现扫。其他原因的失败凭证还在，不用让顾客再出示一次
    if (noCodeStored && /会员码/.test(e?.message || '')) noCodeFailed.value = true
    nextTick(() => codeRef.value?.focus())
    throw e
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.form-tip { width: 100%; color: #909399; font-size: 12px; line-height: 18px; margin-top: 4px; }
.mixed-tip { width: 100%; margin-top: 6px; padding: 6px 10px; border-radius: 6px; background: #fdf6ec; color: #b88230; font-size: 12px; line-height: 18px; }
.mixed-tip strong { color: #e6a23c; }
.summary { display: flex; justify-content: flex-end; gap: 24px; padding: 12px 16px; background: #f8fafc; border-radius: 8px; color: #606266; }
.summary strong { color: #f56c6c; font-size: 18px; margin-left: 4px; }
</style>
