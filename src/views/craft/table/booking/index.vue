<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="台位" prop="seatId">
        <el-select v-model="queryParams.seatId" placeholder="全部台位" clearable filterable style="width: 180px">
          <el-option v-for="seat in seatOptions" :key="seat.seatId" :label="`${seat.floorName} · ${seat.seatName}`" :value="seat.seatId" />
        </el-select>
      </el-form-item>
      <el-form-item label="项目" prop="bizType">
        <el-select v-model="queryParams.bizType" placeholder="全部" clearable style="width: 120px">
          <el-option label="拼豆" value="BEAD" />
          <el-option label="美甲意向" value="NAIL" />
        </el-select>
      </el-form-item>
      <el-form-item label="客户姓名" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户姓名" clearable style="width: 180px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable style="width: 180px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="预约状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="预约状态" clearable style="width: 180px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="预约时间" style="width: 308px">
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
      <el-form-item v-if="queryParams.groupNo" label="同组">
        <el-tag closable disable-transitions @close="clearGroup">{{ queryParams.groupNo }}</el-tag>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="bookingList">
      <el-table-column label="项目" align="center" width="90">
        <template #default="scope"><el-tag :type="scope.row.bizType === 'NAIL' ? 'danger' : 'primary'" size="small" disable-transitions>{{ scope.row.bizType === 'NAIL' ? '美甲' : '拼豆' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="台位" align="center" width="110">
        <template #default="scope">{{ scope.row.seatName || '—' }}</template>
      </el-table-column>
      <el-table-column label="楼层/区域" align="center" width="150">
        <template #default="scope">{{ scope.row.seatId ? `${scope.row.floorName} · ${scope.row.areaName}` : '待分配工位' }}</template>
      </el-table-column>
      <el-table-column label="意向项目 / 美甲师 / 备注" min-width="200" show-overflow-tooltip>
        <template #default="scope">
          <template v-if="scope.row.bizType === 'NAIL'">
            <div>
              <span>{{ scope.row.serviceName || '到店选款式' }}</span>
              <el-tag v-if="scope.row.technicianName" size="small" type="danger" effect="plain" style="margin-left: 6px">{{ scope.row.technicianName }}</el-tag>
              <span v-else class="sub" style="margin-left: 6px">美甲师到店安排</span>
            </div>
            <div v-if="scope.row.remark" class="sub">备注：{{ scope.row.remark }}</div>
          </template>
          <span v-else class="no-action">{{ scope.row.remark || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="会员" align="center" width="130">
        <template #default="scope">
          <template v-if="scope.row.memberNo">{{ scope.row.memberNickname || '微信用户' }}<div class="sub">{{ scope.row.memberNo }}</div></template>
          <span v-else class="no-action">—</span>
        </template>
      </el-table-column>
      <el-table-column label="同组" align="center" width="80">
        <template #default="scope">
          <el-tooltip v-if="scope.row.groupNo" :content="`预约组 ${scope.row.groupNo}，点击只看同组`" placement="top">
            <el-tag class="group-tag" size="small" effect="plain" disable-transitions @click="filterGroup(scope.row.groupNo)">{{ scope.row.groupNo.slice(-4) }}</el-tag>
          </el-tooltip>
          <span v-else class="no-action">—</span>
        </template>
      </el-table-column>
      <el-table-column label="客户姓名" align="center" prop="customerName" width="110" />
      <el-table-column label="手机号" align="center" prop="phone" width="130" />
      <el-table-column label="来源" align="center" width="100">
        <template #default="scope">{{ sourceLabel(scope.row.source) }}</template>
      </el-table-column>
      <el-table-column label="预约时段" align="center" width="320">
        <template #default="scope">{{ scope.row.startTime }} 至 {{ scope.row.endTime }}</template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="100">
        <template #default="scope">
          <el-tag :type="statusMeta(scope.row.status).type" disable-transitions>{{ statusMeta(scope.row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
        <template #default="scope">
          <template v-if="scope.row.status === 'RESERVED'">
            <el-tooltip content="核销开台" placement="top">
              <el-button link type="primary" icon="VideoPlay" @click="handleCheckIn(scope.row)" v-hasPermi="['craft:table:open']"></el-button>
            </el-tooltip>
            <el-tooltip content="改期" placement="top">
              <el-button link type="primary" icon="Calendar" @click="handleReschedule(scope.row)" v-hasPermi="['craft:table:edit']"></el-button>
            </el-tooltip>
            <el-tooltip content="取消预约" placement="top">
              <el-button link type="danger" icon="CircleClose" @click="handleCancel(scope.row)" v-hasPermi="['craft:table:edit']"></el-button>
            </el-tooltip>
          </template>
          <template v-else-if="scope.row.status === 'INTENT' || scope.row.status === 'CONFIRMED'">
            <el-tooltip v-if="scope.row.status === 'INTENT'" content="电话确认/指派美甲师" placement="top">
              <el-button link type="primary" icon="Phone" @click="handleConfirmIntent(scope.row)" v-hasPermi="['craft:table:edit']"></el-button>
            </el-tooltip>
            <el-tooltip content="分配美甲工位开台" placement="top">
              <el-button link type="success" icon="VideoPlay" @click="handleNailCheckIn(scope.row)" v-hasPermi="['craft:table:open']"></el-button>
            </el-tooltip>
            <el-tooltip content="取消预约" placement="top">
              <el-button link type="danger" icon="CircleClose" @click="handleCancelIntent(scope.row)" v-hasPermi="['craft:table:edit']"></el-button>
            </el-tooltip>
          </template>
          <span v-else class="no-action">—</span>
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

    <!-- 预约改期对话框 -->
    <el-dialog title="预约改期" v-model="openReschedule" width="520px" append-to-body destroy-on-close>
      <el-form ref="rescheduleRef" :model="rescheduleForm" :rules="rescheduleRules" label-width="88px">
        <el-form-item label="预约台位">
          <el-input :model-value="rescheduleForm.seatName" disabled />
        </el-form-item>
        <el-form-item label="客户">
          <el-input :model-value="`${rescheduleForm.customerName || ''} ${rescheduleForm.phone || ''}`" disabled />
        </el-form-item>
        <el-form-item label="原时段">
          <el-input :model-value="`${rescheduleForm.startTime} 至 ${rescheduleForm.endTime}`" disabled />
        </el-form-item>
        <el-form-item label="新时段" prop="timeRange">
          <el-date-picker
            v-model="rescheduleForm.timeRange"
            type="datetimerange"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            :disabled-date="disablePastDate"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="submitting" @click="submitReschedule">确 定</el-button>
          <el-button @click="openReschedule = false">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 美甲电话确认对话框 -->
    <el-dialog title="电话确认美甲预约" v-model="openConfirmNail" width="480px" append-to-body destroy-on-close>
      <el-form label-width="92px">
        <el-form-item label="客户">{{ nailConfirmForm.customerName }}（{{ nailConfirmForm.phone }}）</el-form-item>
        <el-form-item label="预约时段">{{ nailConfirmForm.startTime }} 至 {{ nailConfirmForm.endTime }}</el-form-item>
        <el-form-item label="意向项目">{{ nailConfirmForm.serviceName || '到店选款式' }}</el-form-item>
        <el-form-item v-if="nailConfirmForm.remark" label="顾客备注">{{ nailConfirmForm.remark }}</el-form-item>
        <el-form-item label="指派美甲师">
          <el-select v-model="nailConfirmForm.technicianId" placeholder="到店安排（选填）" clearable style="width: 100%">
            <el-option v-for="t in technicianOptions" :key="t.technicianId" :label="t.title ? `${t.name}（${t.title}）` : t.name" :value="t.technicianId" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="openConfirmNail = false">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitConfirmNail">确认预约</el-button>
      </template>
    </el-dialog>

    <!-- 美甲预约一键开台对话框 -->
    <el-dialog title="美甲预约分配工位开台" v-model="openNailCheckIn" width="500px" append-to-body destroy-on-close>
      <el-alert v-if="!freeNailSeats.length" title="当前没有可用的空闲美甲工位" description="请先在「门店运营 → 开台管理 → 编辑布局」中新建业务类型为「美甲」的区域并启用美甲工位。" type="warning" :closable="false" show-icon style="margin-bottom: 14px" />
      <el-form label-width="96px">
        <el-form-item label="客户">{{ nailCheckInForm.customerName }}（{{ nailCheckInForm.phone }}）</el-form-item>
        <el-form-item label="意向项目">{{ nailCheckInForm.serviceName || '到店选款式' }}</el-form-item>
        <el-form-item v-if="nailCheckInForm.remark" label="顾客备注">{{ nailCheckInForm.remark }}</el-form-item>
        <el-form-item label="美甲工位" required>
          <el-select v-model="nailCheckInForm.seatId" placeholder="请选择空闲美甲工位" style="width: 100%">
            <el-option v-for="s in freeNailSeats" :key="s.seatId" :label="`${s.floorName} · ${s.areaName} · ${s.seatName}`" :value="s.seatId" />
          </el-select>
        </el-form-item>
        <el-form-item label="服务美甲师">
          <el-select v-model="nailCheckInForm.technicianId" placeholder="请选择美甲师（选填）" clearable style="width: 100%">
            <el-option v-for="t in technicianOptions" :key="t.technicianId" :label="t.title ? `${t.name}（${t.title}）` : t.name" :value="t.technicianId" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="openNailCheckIn = false">取 消</el-button>
        <el-button v-if="!freeNailSeats.length" type="warning" plain @click="goTablePage">前往配置美甲工位</el-button>
        <el-button type="primary" :disabled="!nailCheckInForm.seatId" :loading="submitting" @click="submitNailCheckIn">核销并开台</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftTableBooking">
import { cancelIntentBooking, cancelTableBooking, confirmIntentBooking, listTable, listTableBooking, openTable, rescheduleTableBooking } from '@/api/craft/table'
import { listTechnicianOptions } from '@/api/craft/technician'
import { useRouter } from 'vue-router'

const { proxy } = getCurrentInstance()
const router = useRouter()

// craft 模块没有字典数据，状态沿用页面内常量（与后端 craft_table_booking.status 一致）。
const statusOptions = [
  { value: 'RESERVED', label: '待核销', type: 'warning' },
  { value: 'CHECKED_IN', label: '已核销', type: 'success' },
  { value: 'COMPLETED', label: '已完成', type: 'info' },
  { value: 'CANCELLED', label: '已取消', type: 'danger' },
  { value: 'EXPIRED', label: '已过期', type: 'info' },
  { value: 'INTENT', label: '美甲待确认', type: 'warning' },
  { value: 'CONFIRMED', label: '美甲已确认', type: 'success' }
]
const sourceOptions = [
  { value: 'MINI_PROGRAM', label: '小程序' },
  { value: 'ADMIN', label: '后台' }
]

const bookingList = ref([])
const seatOptions = ref([])
const technicianOptions = ref([])
const loading = ref(true)
const showSearch = ref(true)
const submitting = ref(false)
const openReschedule = ref(false)
const openConfirmNail = ref(false)
const nailConfirmForm = ref({})
const openNailCheckIn = ref(false)
const nailCheckInForm = ref({})
const freeNailSeats = computed(() => seatOptions.value.filter(s => s.bizType === 'NAIL' && s.enabled && s.status === 'FREE'))
const total = ref(0)
const dateRange = ref([])

const data = reactive({
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    seatId: undefined,
    bizType: undefined,
    customerName: undefined,
    phone: undefined,
    status: undefined,
    groupNo: undefined
  },
  rescheduleForm: {},
  rescheduleRules: {
    timeRange: [{ required: true, type: 'array', min: 2, message: '请选择新的预约起止时间', trigger: 'change' }]
  }
})

const { queryParams, rescheduleForm, rescheduleRules } = toRefs(data)

function statusMeta(status) { return statusOptions.find(item => item.value === status) || { label: status, type: 'info' } }
function sourceLabel(source) { return sourceOptions.find(item => item.value === source)?.label || source }
function disablePastDate(date) { return date.getTime() < new Date().setHours(0, 0, 0, 0) }

/** 查询预约列表 */
function getList() {
  loading.value = true
  listTableBooking(proxy.addDateRange(queryParams.value, dateRange.value)).then(response => {
    bookingList.value = response.rows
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
  queryParams.value.groupNo = undefined
  proxy.resetForm('queryRef')
  handleQuery()
}

/** 只看同一组预约 */
function filterGroup(groupNo) {
  queryParams.value.groupNo = groupNo
  handleQuery()
}

/** 清除同组筛选 */
function clearGroup() {
  queryParams.value.groupNo = undefined
  handleQuery()
}

/** 核销并开台 */
function handleCheckIn(row) {
  proxy.$modal.confirm(`确定核销「${row.customerName}」的预约并为台位 ${row.seatName} 开台吗？`).then(() => {
    return openTable({ seatId: row.seatId, bookingId: row.bookingId })
  }).then(res => {
    if (row.memberId && !res.data?.memberId) proxy.$modal.msgWarning('预约已核销并开台。预约会员已在其他台位开台或已停用，本台按散客开台')
    else proxy.$modal.msgSuccess(row.memberId ? '预约已核销并开台，已关联预约会员' : '预约已核销并开台')
    getList()
  }).catch(() => {})
}

/** 取消预约 */
function handleCancel(row) {
  proxy.$modal.confirm(`确定取消「${row.customerName}」在 ${row.seatName} 的预约吗？`).then(() => {
    return cancelTableBooking(row.bookingId)
  }).then(() => {
    proxy.$modal.msgSuccess('预约已取消')
    getList()
  }).catch(() => {})
}

/** 美甲意向：打开电话确认并指派美甲师弹窗 */
function handleConfirmIntent(row) {
  nailConfirmForm.value = { ...row, technicianId: row.technicianId || undefined }
  openConfirmNail.value = true
}

function submitConfirmNail() {
  submitting.value = true
  confirmIntentBooking(nailConfirmForm.value.bookingId, { technicianId: nailConfirmForm.value.technicianId || null }).then(() => {
    proxy.$modal.msgSuccess('已电话确认')
    openConfirmNail.value = false
    getList()
  }).finally(() => { submitting.value = false })
}

/** 美甲意向：一键分配空闲美甲工位开台 */
async function handleNailCheckIn(row) {
  const res = await listTable({})
  seatOptions.value = res.data || []
  nailCheckInForm.value = {
    ...row,
    seatId: freeNailSeats.value[0]?.seatId || undefined,
    technicianId: row.technicianId || undefined
  }
  openNailCheckIn.value = true
}

function submitNailCheckIn() {
  if (!nailCheckInForm.value.seatId) return proxy.$modal.msgWarning('请选择空闲美甲工位')
  submitting.value = true
  openTable({
    seatId: nailCheckInForm.value.seatId,
    bookingId: nailCheckInForm.value.bookingId,
    technicianId: nailCheckInForm.value.technicianId || undefined
  }).then(() => {
    proxy.$modal.msgSuccess('美甲预约已核销并开台')
    openNailCheckIn.value = false
    getList()
  }).finally(() => { submitting.value = false })
}

function goTablePage() {
  openNailCheckIn.value = false
  router.push('/store/table')
}

/** 美甲意向：取消 */
function handleCancelIntent(row) {
  proxy.$modal.confirm(`确定取消「${row.customerName}」的美甲预约吗？`).then(() => {
    return cancelIntentBooking(row.bookingId)
  }).then(() => {
    proxy.$modal.msgSuccess('预约已取消')
    getList()
  }).catch(() => {})
}

/** 打开改期对话框 */
function handleReschedule(row) {
  rescheduleForm.value = { ...row, timeRange: [] }
  openReschedule.value = true
  nextTick(() => proxy.$refs['rescheduleRef']?.clearValidate())
}

/** 提交改期 */
function submitReschedule() {
  proxy.$refs['rescheduleRef'].validate(valid => {
    if (!valid) return
    submitting.value = true
    rescheduleTableBooking(rescheduleForm.value.bookingId, {
      startTime: rescheduleForm.value.timeRange[0],
      endTime: rescheduleForm.value.timeRange[1]
    }).then(() => {
      proxy.$modal.msgSuccess('改期成功')
      openReschedule.value = false
      getList()
    }).finally(() => {
      submitting.value = false
    })
  })
}

getList()
listTable({}).then(response => { seatOptions.value = response.data || [] })
listTechnicianOptions().then(response => { technicianOptions.value = response.data || [] }).catch(() => {})
</script>

<style scoped>
.no-action { color: #c0c4cc; }
.group-tag { cursor: pointer; }
.sub { font-size: 12px; color: var(--el-text-color-secondary); }
</style>
