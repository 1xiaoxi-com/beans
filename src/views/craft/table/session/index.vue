<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="台位" prop="seatId">
        <el-select v-model="queryParams.seatId" placeholder="全部台位" clearable filterable style="width: 180px">
          <el-option v-for="seat in seatOptions" :key="seat.seatId" :label="`${seat.floorName} · ${seat.seatName}`" :value="seat.seatId" />
        </el-select>
      </el-form-item>
      <el-form-item label="会员号" prop="memberNo">
        <el-input v-model="queryParams.memberNo" placeholder="如 D0000001" clearable style="width:140px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="支付渠道" prop="payChannel">
        <el-select v-model="queryParams.payChannel" placeholder="全部" clearable style="width:120px"><el-option v-for="c in CHANNELS" :key="c.value" :label="c.label" :value="c.value" /></el-select>
      </el-form-item>
      <el-form-item label="最终套餐">
        <el-select v-model="packageId" placeholder="全部" clearable filterable style="width:160px"><el-option v-for="p in packageOptions" :key="p.packageId" :label="p.packageName" :value="p.packageId" /></el-select>
      </el-form-item>
      <el-form-item label="客户姓名" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户姓名" clearable style="width: 180px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable style="width: 180px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="开台状态" clearable style="width: 180px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="开台时间" style="width: 308px">
        <el-date-picker
          v-model="dateRange"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
        ></el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="sessionList">
      <el-table-column label="台位" align="center" prop="seatName" width="110" />
      <el-table-column label="楼层/区域" align="center" width="150">
        <template #default="scope">{{ scope.row.floorName }} · {{ scope.row.areaName }}</template>
      </el-table-column>
      <el-table-column label="会员" align="center" width="140">
        <template #default="scope">
          <template v-if="scope.row.memberId">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ scope.row.memberNo }}</div></template>
          <span v-else class="sub">{{ scope.row.customerName || '散客' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="客户姓名" align="center" prop="customerName" width="110">
        <template #default="scope">{{ scope.row.customerName || '—' }}</template>
      </el-table-column>
      <el-table-column label="手机号" align="center" prop="phone" width="130">
        <template #default="scope">{{ scope.row.phone || '—' }}</template>
      </el-table-column>
      <el-table-column label="预约单" align="center" width="100">
        <template #default="scope">{{ scope.row.bookingId ? `#${scope.row.bookingId}` : '—' }}</template>
      </el-table-column>
      <el-table-column label="美甲师" align="center" width="100">
        <template #default="scope">{{ scope.row.technicianName || '—' }}</template>
      </el-table-column>
      <el-table-column label="开台时间" align="center" prop="openTime" width="170" />
      <el-table-column label="计时" align="center" width="110">
        <template #default="scope">{{ scope.row.durationMinutes ? `${scope.row.durationMinutes} 分钟` : '全天' }}</template>
      </el-table-column>
      <el-table-column label="计划结束" align="center" width="170">
        <template #default="scope">{{ scope.row.plannedEndTime || '—' }}</template>
      </el-table-column>
      <el-table-column label="结束时间" align="center" width="170">
        <template #default="scope">{{ scope.row.closeTime || '—' }}</template>
      </el-table-column>
      <el-table-column label="实际时长" align="center" width="120">
        <template #default="scope">{{ elapsedText(scope.row) }}</template>
      </el-table-column>
      <el-table-column label="消费单" align="center" width="180">
        <template #default="scope">{{ scope.row.settleNo || '—' }}</template>
      </el-table-column>
      <el-table-column label="最终套餐" align="center" min-width="150">
        <template #default="scope">{{ scope.row.packageName || '—' }}</template>
      </el-table-column>
      <el-table-column label="支付渠道" align="center" width="100">
        <template #default="scope">{{ channelLabel(scope.row.payChannel) }}</template>
      </el-table-column>
      <el-table-column label="扣款金额" align="center" width="100">
        <template #default="scope">{{ scope.row.settleId ? `¥${Number(scope.row.deductAmount || 0).toFixed(2)}` : '—' }}</template>
      </el-table-column>
      <el-table-column label="积分" align="center" width="70">
        <template #default="scope">{{ scope.row.settleId ? scope.row.points : '—' }}</template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.status === 'OPEN' ? 'warning' : (scope.row.status === 'VOIDED' ? 'danger' : 'info')" disable-transitions>{{ statusLabel(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script setup name="CraftTableSession">
import { listTable, listTableSession } from '@/api/craft/table'
import { CHANNELS, channelLabel } from '@/views/craft/settle/channel'
import { listPackage } from '@/api/craft/package'

const { proxy } = getCurrentInstance()

const statusOptions = [
  { value: 'OPEN', label: '使用中' },
  { value: 'CLOSED', label: '已结束' },
  { value: 'VOIDED', label: '已作废' }
]

const sessionList = ref([])
const seatOptions = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)
const dateRange = ref([])
const packageId = ref(undefined)
const packageOptions = ref([])

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    seatId: undefined,
    customerName: undefined,
    phone: undefined,
    status: undefined,
    memberNo: undefined,
    payChannel: undefined
  }
})

const { queryParams } = toRefs(data)

function statusLabel(status) { return statusOptions.find(item => item.value === status)?.label || status }

/** 实际时长：未结束的流水按当前时间计算。 */
function elapsedText(row) {
  if (!row.openTime) return '—'
  const end = row.closeTime ? new Date(row.closeTime.replace(/-/g, '/')) : new Date()
  const minutes = Math.max(0, Math.round((end - new Date(row.openTime.replace(/-/g, '/'))) / 60000))
  return `${Math.floor(minutes / 60)} 小时 ${minutes % 60} 分`
}

/** 查询开台记录列表 */
function getList() {
  loading.value = true
  const query = proxy.addDateRange({ ...queryParams.value }, dateRange.value)
  if (packageId.value) query['params[packageId]'] = packageId.value
  listTableSession(query).then(response => {
    sessionList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  dateRange.value = []
  packageId.value = undefined
  proxy.resetForm('queryRef')
  handleQuery()
}

getList()
listTable({}).then(response => { seatOptions.value = response.data || [] })
listPackage({ pageNum: 1, pageSize: 200 }).then(res => { packageOptions.value = res.rows || [] })
</script>

<style scoped>
.sub { font-size: 12px; color: #909399; }
</style>
