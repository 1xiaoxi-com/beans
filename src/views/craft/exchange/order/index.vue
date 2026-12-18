<template>
  <div class="app-container">
    <el-alert type="info" :closable="false" show-icon class="mb8"
      title="先扫顾客的会员码，下方列出该会员的待领取兑换单；确认商品后点「核销领取」。超过领取截止时间的兑换单请先取消，积分会自动退回。" />
    <el-card shadow="never" class="mb16">
      <member-picker v-model="member" style="flex:1" />
    </el-card>

    <el-table v-if="member" v-loading="loading" :data="pendingRows" empty-text="该会员没有待领取的兑换单">
      <el-table-column label="商品" min-width="180">
        <template #default="s">
          <div class="goods"><el-image v-if="s.row.goodsImage" :src="imgUrl(s.row.goodsImage)" style="width:36px;height:36px;border-radius:6px" fit="cover" />
            <span>{{ s.row.goodsName }}</span></div>
          <div class="sub">{{ s.row.orderNo }}</div>
        </template>
      </el-table-column>
      <el-table-column label="积分" prop="points" width="90" align="right" />
      <el-table-column label="领取截止" prop="expireTime" width="170" />
      <el-table-column label="状态" width="100" align="center"><template #default="s"><el-tag type="warning" size="small">待领取</el-tag></template></el-table-column>
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="s">
          <el-button size="small" type="success" :loading="picking === s.row.orderId" @click="pick(s.row)" v-hasPermi="['craft:exchange:pick']">核销领取</el-button>
          <el-button size="small" type="danger" plain @click="cancel(s.row)" v-hasPermi="['craft:exchange:cancel']">取消</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-divider content-position="left">全部兑换单</el-divider>
    <el-row :gutter="10" class="mb8">
      <el-col :span="4">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable @change="getList">
          <el-option label="待领取" value="PENDING" />
          <el-option label="已领取" value="PICKED" />
          <el-option label="已取消/超时" value="CLOSED" />
        </el-select>
      </el-col>
      <el-col :span="4"><el-input v-model="queryParams.memberNo" placeholder="会员号" clearable @keyup.enter="getList" /></el-col>
      <el-col :span="4"><el-input v-model="queryParams.orderNo" placeholder="兑换单号" clearable @keyup.enter="getList" /></el-col>
      <el-col :span="4"><el-input v-model="queryParams.goodsName" placeholder="商品名称" clearable @keyup.enter="getList" /></el-col>
      <el-col :span="7">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" start-placeholder="开始日期" end-placeholder="结束日期" style="width:100%" />
      </el-col>
      <el-col :span="1.5"><el-button type="primary" icon="Search" @click="getList">查询</el-button></el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="兑换单号" prop="orderNo" width="200" />
      <el-table-column label="会员" min-width="140">
        <template #default="s">{{ s.row.memberNickname }}<div class="sub">{{ s.row.memberNo }}</div></template>
      </el-table-column>
      <el-table-column label="商品" prop="goodsName" min-width="120" />
      <el-table-column label="积分" prop="points" width="80" align="right" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="s"><el-tag :type="statusMeta(s.row).type" size="small">{{ statusMeta(s.row).label }}</el-tag></template>
      </el-table-column>
      <el-table-column label="兑换时间" prop="createTime" width="170" />
      <el-table-column label="领取截止" prop="expireTime" width="170" />
      <el-table-column label="核销 / 取消" min-width="200">
        <template #default="s">
          <template v-if="s.row.status === 'PICKED'">{{ s.row.pickBy }} · {{ s.row.pickTime }}</template>
          <template v-else-if="s.row.status === 'CANCELLED' || s.row.status === 'EXPIRED'">{{ s.row.cancelReason || '—' }}</template>
          <span v-else class="sub">—</span>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup name="CraftExchangeOrder">
import MemberPicker from '@/views/craft/table/components/MemberPicker.vue'
import { listExchangeOrder, pickOrder, cancelOrder } from '@/api/craft/exchange'

const { proxy } = getCurrentInstance()
const member = ref(null)
const loading = ref(false)
const picking = ref(null)
const pendingRows = ref([])
const list = ref([])
const total = ref(0)
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, status: '', memberNo: '', orderNo: '', goodsName: '' })

function imgUrl(path) { return !path ? '' : /^https?:/.test(path) ? path : import.meta.env.VITE_APP_BASE_API + path }
function statusMeta(row) {
  if (row.status === 'PENDING') return { label: '待领取', type: 'warning' }
  if (row.status === 'PICKED') return { label: '已领取', type: 'success' }
  if (row.status === 'EXPIRED') return { label: '超时取消', type: 'info' }
  return { label: '已取消', type: 'info' }
}

/** 扫码后的待领取兑换单：列表接口按会员号查询，只取待领取 */
async function loadPending() {
  if (!member.value) { pendingRows.value = []; return }
  const res = await listExchangeOrder({ pageNum: 1, pageSize: 50, memberNo: member.value.memberNo, status: 'PENDING' })
  pendingRows.value = res.rows
}
watch(member, loadPending)

function getList() {
  loading.value = true
  listExchangeOrder(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => { loading.value = false; if (member.value) loadPending() })
}

async function pick(row) {
  picking.value = row.orderId
  try {
    await proxy.$modal.confirm(`确认已向「${row.memberNickname}」交付「${row.goodsName}」？`)
    await pickOrder(row.orderId)
    proxy.$modal.msgSuccess('已核销领取')
    getList()
  } catch (e) {} finally { picking.value = null }
}
function cancel(row) {
  proxy.$prompt('取消原因（积分会退回会员）', '取消兑换', { inputPlaceholder: '如：商品缺货' }).then(({ value }) => {
    if (!value || !value.trim()) return proxy.$modal.msgWarning('请填写取消原因')
    return cancelOrder(row.orderId, value.trim()).then(() => { proxy.$modal.msgSuccess('已取消，积分已退回'); getList() })
  }).catch(() => {})
}

getList()
</script>

<style scoped>
.mb8 { margin-bottom: 8px; }
.mb16 { margin-bottom: 16px; }
.sub { font-size: 12px; color: #909399; }
.goods { display: flex; align-items: center; gap: 8px; }
</style>
