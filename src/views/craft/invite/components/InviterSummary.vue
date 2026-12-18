<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="邀请人会员号" prop="inviterNo"><el-input v-model="queryParams.inviterNo" clearable style="width:140px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="绑定日期">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><span class="list-tip">按邀请人统计。到店 = 被邀请人完成过首次结算；选了绑定日期时只统计这段时间内绑定的邀请关系，累计返利不受日期影响。</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="邀请人" min-width="150">
        <template #default="scope">{{ scope.row.inviterNickname || '微信用户' }}<div class="sub">{{ scope.row.inviterNo }}</div></template>
      </el-table-column>
      <el-table-column label="邀请人数" prop="inviteCount" width="110" align="center" />
      <el-table-column label="到店人数" prop="arrivedCount" width="110" align="center" />
      <el-table-column label="到店转化率" width="120" align="center">
        <template #default="scope">{{ rateText(scope.row) }}</template>
      </el-table-column>
      <el-table-column label="累计返利" width="120" align="right"><template #default="scope">¥{{ Number(scope.row.rebateTotal || 0).toFixed(2) }}</template></el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
  </div>
</template>

<script setup>
import { listInviterSummary } from '@/api/craft/invite'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const dateRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, inviterNo: undefined })

/** 到店转化率 = 到店人数 / 邀请人数 */
function rateText(row) {
  const invited = Number(row.inviteCount || 0)
  return invited ? `${(Number(row.arrivedCount || 0) * 100 / invited).toFixed(1)}%` : '—'
}
function getList() {
  loading.value = true
  listInviterSummary(proxy.addDateRange({ ...queryParams }, dateRange.value)).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; }
</style>
