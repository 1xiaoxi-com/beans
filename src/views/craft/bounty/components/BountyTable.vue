<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="编号" prop="bountyNo"><el-input v-model="queryParams.bountyNo" clearable style="width:190px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="标题" prop="title"><el-input v-model="queryParams.title" clearable style="width:160px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="会员号"><el-input v-model="memberNo" placeholder="发布人或接单人" clearable style="width:150px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item v-if="!fixedStatus" label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:110px"><el-option v-for="s in STATUS" :key="s.value" :label="s.label" :value="s.value" /></el-select>
      </el-form-item>
      <el-form-item label="发布日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><span class="list-tip">{{ tip }}</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="参考图" width="80" align="center"><template #default="s"><image-preview :src="imageList(s.row.images)[0]" :width="48" :height="48" /></template></el-table-column>
      <el-table-column label="悬赏" min-width="200">
        <template #default="s"><el-link type="primary" @click="openDetail(s.row)">{{ s.row.title }}</el-link><div class="sub">{{ s.row.bountyNo }} · {{ DIFFICULTY[s.row.difficulty] }} · {{ s.row.beadSize }} · {{ s.row.productForm }}</div></template>
      </el-table-column>
      <el-table-column label="奖励" prop="reward" width="80" align="center" />
      <el-table-column label="发布人" min-width="120"><template #default="s">{{ s.row.publisherNickname || '微信用户' }}<div class="sub">{{ s.row.publisherNo }}</div></template></el-table-column>
      <el-table-column label="接单人" min-width="120"><template #default="s"><template v-if="s.row.takerId">{{ s.row.takerNickname || '微信用户' }}<div class="sub">{{ s.row.takerNo }}</div></template><span v-else class="sub">申请 {{ s.row.applyCount }} 人</span></template></el-table-column>
      <el-table-column label="截止时间" prop="deadline" width="160" />
      <el-table-column v-if="showSecurity" label="内容检测" min-width="160" show-overflow-tooltip><template #default="s"><span :class="{ danger: (s.row.securityResult || '').startsWith('风险') }">{{ s.row.securityResult }}</span></template></el-table-column>
      <el-table-column label="状态" width="90" align="center"><template #default="s"><el-tag :type="statusMeta(s.row.status).type" size="small">{{ statusMeta(s.row.status).label }}</el-tag></template></el-table-column>
      <el-table-column label="发布时间" prop="createTime" width="160" />
      <el-table-column label="操作" :width="actionWidth" align="center" fixed="right">
        <template #default="s"><slot name="actions" :row="s.row" :reload="getList" /></template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <bounty-drawer v-model="drawerVisible" :bounty-id="currentId" />
  </div>
</template>

<script setup>
import { listBounty } from '@/api/craft/bounty'
import BountyDrawer from './BountyDrawer.vue'
import { STATUS, statusMeta, imageList, DIFFICULTY } from './meta'

const props = defineProps({
  fixedStatus: { type: String, default: '' },
  tip: { type: String, default: '' },
  showSecurity: { type: Boolean, default: false },
  actionWidth: { type: Number, default: 140 }
})
const { proxy } = getCurrentInstance()
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const memberNo = ref('')
const drawerVisible = ref(false)
const currentId = ref(null)
const queryParams = reactive({ pageNum: 1, pageSize: 10, bountyNo: undefined, title: undefined, status: props.fixedStatus || undefined })

function getList() {
  loading.value = true
  const query = proxy.addDateRange({ ...queryParams }, dateRange.value)
  if (memberNo.value.trim()) query['params[memberNo]'] = memberNo.value.trim().toUpperCase()
  listBounty(query).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; memberNo.value = ''; proxy.resetForm('queryRef'); queryParams.status = props.fixedStatus || undefined; handleQuery() }
function openDetail(row) { currentId.value = row.bountyId; drawerVisible.value = true }
defineExpose({ reload: getList, openDetail })
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; }
.danger { color: #f56c6c; }
</style>
