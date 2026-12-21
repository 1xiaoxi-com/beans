<template>
  <div class="app-container">
    <el-alert title="展示小程序微信支付充值订单及门店线下代充订单；线下代充将按所选套餐自动发放本金、赠送金与赠送积分。" type="info" :closable="false" show-icon class="mb8" />
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="订单号" prop="orderNo"><el-input v-model="queryParams.orderNo" clearable style="width:200px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="会员号" prop="memberNo"><el-input v-model="queryParams.memberNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:120px"><el-option v-for="s in STATUS" :key="s.value" :label="s.label" :value="s.value" /></el-select>
      </el-form-item>
      <el-form-item label="下单日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="openOfflineDialog" v-hasPermi="['craft:recharge:add']">门店代充</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['craft:recharge:list']">导出 Excel</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="订单号" prop="orderNo" width="200" />
      <el-table-column label="会员" min-width="130"><template #default="scope">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ scope.row.memberNo }}</div></template></el-table-column>
      <el-table-column label="实付" width="100" align="right"><template #default="scope">¥{{ money(scope.row.amount) }}</template></el-table-column>
      <el-table-column label="赠送" width="140"><template #default="scope">¥{{ money(scope.row.giftAmount) }} · {{ scope.row.giftPoints }} 积分</template></el-table-column>
      <el-table-column label="状态" width="90" align="center"><template #default="scope"><el-tag :type="statusMeta(scope.row.status).type" size="small">{{ statusMeta(scope.row.status).label }}</el-tag></template></el-table-column>
      <el-table-column label="支付凭证/单号" min-width="200">
        <template #default="scope">
          <el-tag v-if="scope.row.transactionId?.startsWith('OFFLINE:')" type="warning" size="small">{{ scope.row.transactionId.replace('OFFLINE:', '线下 · ') }}</el-tag>
          <span v-else>{{ scope.row.transactionId || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="支付时间" prop="payTime" width="170" />
      <el-table-column label="已提现退款" width="140"><template #default="scope">{{ Number(scope.row.refundedAmount) ? `¥${money(scope.row.refundedAmount)} · 扣回 ${scope.row.clawedPoints} 积分` : '—' }}</template></el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="offlineDialog" title="门店线下代充" width="520px" append-to-body destroy-on-close>
      <el-form label-width="88px">
        <el-form-item label="充值会员" required>
          <member-picker v-model="offlineForm.member" style="width: 100%" />
        </el-form-item>
        <el-form-item label="充值套餐" required>
          <el-select v-model="offlineForm.packageId" placeholder="请选择上架充值套餐" style="width: 100%">
            <el-option v-for="p in activePackages" :key="p.packageId" :label="`充 ¥${money(p.amount)}（送 ¥${money(p.giftAmount)} + ${p.giftPoints} 积分）`" :value="p.packageId" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款方式" required>
          <el-radio-group v-model="offlineForm.payMethod">
            <el-radio-button v-for="m in PAY_METHODS" :key="m" :value="m">{{ m }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="offlineForm.remark" maxlength="100" placeholder="选填，如收款流水说明" />
        </el-form-item>
      </el-form>
      <div v-if="selectedPkg" class="preview-box">
        实付 <strong>¥{{ money(selectedPkg.amount) }}</strong> · 到账本金 ¥{{ money(selectedPkg.amount) }} + 赠金 ¥{{ money(selectedPkg.giftAmount) }} + <strong>{{ selectedPkg.giftPoints }} 积分</strong>
      </div>
      <template #footer>
        <el-button @click="offlineDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitOffline">确认代充入账</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftRechargeOrder">
import { listRechargeOrder, listRechargePackage, offlineRecharge } from '@/api/craft/recharge'
import MemberPicker from '@/views/craft/table/components/MemberPicker.vue'

const { proxy } = getCurrentInstance()
const STATUS = [{ value: 'PENDING', label: '待支付', type: 'warning' }, { value: 'PAID', label: '已支付', type: 'success' }, { value: 'CLOSED', label: '已关闭', type: 'info' }]
const PAY_METHODS = ['微信收款码', '支付宝', '现金', '刷卡']
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, orderNo: undefined, memberNo: undefined, status: undefined })
const offlineDialog = ref(false)
const activePackages = ref([])
const offlineForm = reactive({ member: null, packageId: null, payMethod: '微信收款码', remark: '' })
const selectedPkg = computed(() => activePackages.value.find(p => p.packageId === offlineForm.packageId))

function money(value) { return Number(value || 0).toFixed(2) }
function statusMeta(value) { return STATUS.find(s => s.value === value) || { label: value, type: 'info' } }
function getList() { loading.value = true; listRechargeOrder(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
function handleExport() {
  proxy.download('craft/recharge/order/export', proxy.addDateRange({ ...queryParams }, dateRange.value), `充值订单_${new Date().getTime()}.xlsx`)
}

async function openOfflineDialog() {
  Object.assign(offlineForm, { member: null, packageId: null, payMethod: '微信收款码', remark: '' })
  const res = await listRechargePackage({ pageNum: 1, pageSize: 100, status: '0' })
  const now = Date.now()
  activePackages.value = (res.rows || []).filter(p => (!p.startTime || new Date(p.startTime.replace(/-/g, '/')).getTime() <= now) && (!p.endTime || new Date(p.endTime.replace(/-/g, '/')).getTime() > now))
  offlineDialog.value = true
}

async function submitOffline() {
  if (!offlineForm.member?.memberId) return proxy.$modal.msgWarning('请先识别或选择充值会员')
  if (!offlineForm.packageId) return proxy.$modal.msgWarning('请选择充值套餐')
  try {
    await proxy.$modal.confirm(`确认为会员「${offlineForm.member.nickname || offlineForm.member.memberNo}」线下代充 ¥${money(selectedPkg.value?.amount)}（${offlineForm.payMethod}）吗？`)
  } catch { return }
  submitting.value = true
  try {
    await offlineRecharge({ memberId: offlineForm.member.memberId, packageId: offlineForm.packageId, payMethod: offlineForm.payMethod, remark: offlineForm.remark || undefined })
    proxy.$modal.msgSuccess('代充入账成功')
    offlineDialog.value = false
    getList()
  } finally {
    submitting.value = false
  }
}
getList()
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; }
.preview-box { padding: 10px 14px; border-radius: 8px; background: #f0f9eb; color: #529b2e; font-size: 13px; }
</style>
