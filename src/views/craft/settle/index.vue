<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="消费单号" prop="settleNo"><el-input v-model="queryParams.settleNo" clearable style="width:200px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="会员号" prop="memberNo"><el-input v-model="queryParams.memberNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="手机号" prop="memberPhone"><el-input v-model="queryParams.memberPhone" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="套餐" prop="packageId">
        <el-select v-model="packageId" placeholder="全部" clearable filterable style="width:160px"><el-option v-for="p in packageOptions" :key="p.packageId" :label="p.packageName" :value="p.packageId" /></el-select>
      </el-form-item>
      <el-form-item label="支付渠道" prop="payChannel">
        <el-select v-model="queryParams.payChannel" placeholder="全部" clearable style="width:120px"><el-option v-for="c in CHANNELS" :key="c.value" :label="c.label" :value="c.value" /></el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:110px"><el-option label="已完成" value="DONE" /><el-option label="已撤销" value="REVOKED" /></el-select>
      </el-form-item>
      <el-form-item label="结算日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['craft:settle:list']">导出 Excel</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="消费单号" prop="settleNo" width="190" />
      <el-table-column label="台位" prop="seatName" width="80" align="center" />
      <el-table-column label="会员" min-width="140">
        <template #default="scope">
          <template v-if="scope.row.memberId">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ scope.row.memberNo }}</div></template>
          <span v-else class="sub">散客</span>
        </template>
      </el-table-column>
      <el-table-column label="实际时长" width="100" align="center"><template #default="scope">{{ minutesText(scope.row.actualMinutes) }}</template></el-table-column>
      <el-table-column label="最终套餐" min-width="170">
        <template #default="scope">
          <template v-if="scope.row.items && scope.row.items.length">{{ scope.row.items.map(i => i.packageName).join('、') }}</template>
          <span v-else class="sub">{{ scope.row.noScoreReason || '—' }}</span>
          <div v-if="scope.row.changed" class="sub warn">改选：系统匹配 {{ scope.row.matchedPackageName || '无' }}，原因：{{ scope.row.changeReason }}</div>
        </template>
      </el-table-column>
      <el-table-column label="渠道" width="90" align="center"><template #default="scope">{{ channelLabel(scope.row.payChannel) }}</template></el-table-column>
      <el-table-column label="储值价合计" width="130" align="right">
        <template #default="scope">
          ¥{{ money(scope.row.storedAmount) }}
          <div v-if="Number(scope.row.couponDiscount) > 0" class="sub ok">券减 ¥{{ money(scope.row.couponDiscount) }} · {{ scope.row.couponName || '优惠券' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="余额扣款" width="150" align="right">
        <template #default="scope">
          <template v-if="Number(scope.row.deductAmount)">
            ¥{{ money(scope.row.deductAmount) }}
            <div class="sub">赠 {{ money(scope.row.deductGift) }} / 返 {{ money(scope.row.deductRebate) }} / 本 {{ money(scope.row.deductPrincipal) }}</div>
            <div v-if="Number(scope.row.cashAmount) > 0" class="sub warn">现场补差 ¥{{ money(scope.row.cashAmount) }}</div>
          </template>
          <template v-else>—</template>
        </template>
      </el-table-column>
      <el-table-column label="积分" prop="points" width="70" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <el-tooltip v-if="scope.row.status === 'REVOKED'" :content="`${scope.row.revokeBy} 于 ${scope.row.revokeTime} 撤销：${scope.row.revokeReason}`"><el-tag type="info" size="small">已撤销</el-tag></el-tooltip>
          <el-tag v-else type="success" size="small">已完成</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="结算人" prop="createBy" width="90" align="center" />
      <el-table-column label="结算时间" prop="createTime" width="170" />
      <el-table-column label="操作" width="90" align="center" fixed="right">
        <template #default="scope">
          <el-button v-if="canRevoke(scope.row)" link type="danger" @click="handleRevoke(scope.row)" v-hasPermi="['craft:settle:revoke']">撤销</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup name="CraftSettle">
import { listSettle, revokeSettle } from '@/api/craft/settle'
import { listPackage } from '@/api/craft/package'
import { CHANNELS, channelLabel } from './channel'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const packageId = ref(undefined)
const packageOptions = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, settleNo: undefined, memberNo: undefined, memberPhone: undefined, payChannel: undefined, status: undefined })

function money(value) { return Number(value || 0).toFixed(2) }
function minutesText(minutes) { return minutes >= 60 ? `${Math.floor(minutes / 60)} 小时 ${minutes % 60} 分` : `${minutes} 分钟` }
/** 撤销窗口 24 小时，以服务端校验为准，这里只控制按钮显示 */
function canRevoke(row) { return row.status === 'DONE' && Date.now() - new Date(row.createTime.replace(/-/g, '/')).getTime() < 24 * 3600 * 1000 }
function getList() {
  loading.value = true
  const query = proxy.addDateRange({ ...queryParams }, dateRange.value)
  if (packageId.value) query['params[packageId]'] = packageId.value
  listSettle(query).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; packageId.value = undefined; proxy.resetForm('queryRef'); handleQuery() }
function handleExport() {
  const query = proxy.addDateRange({ ...queryParams }, dateRange.value)
  if (packageId.value) query['params[packageId]'] = packageId.value
  proxy.download('craft/settle/export', query, `消费单_${new Date().getTime()}.xlsx`)
}
function handleRevoke(row) {
  const cashNote = Number(row.cashAmount) > 0 ? `；该单含现场补差价 ¥${money(row.cashAmount)}，请线下另行退还顾客` : ''
  const couponNote = row.memberCouponId ? '；已核销的优惠券将同步退回（未过期时可再次使用）' : ''
  proxy.$prompt(`撤销后储值扣款按原明细退回，积分和邀请返利冲回（不足时允许为负）${cashNote}${couponNote}。消费单：${row.settleNo}`, '撤销结算', {
    inputPlaceholder: '请填写撤销原因', inputValidator: v => !!v?.trim() || '请填写撤销原因', confirmButtonText: '确定撤销', type: 'warning'
  }).then(({ value }) => revokeSettle(row.settleId, value.trim())).then(() => { proxy.$modal.msgSuccess('已撤销'); getList() }).catch(() => {})
}
getList()
listPackage({ pageNum: 1, pageSize: 200 }).then(res => { packageOptions.value = res.rows })
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; }
.warn { color: #e6a23c; }
.ok { color: #67c23a; }
</style>
