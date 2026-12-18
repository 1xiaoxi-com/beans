<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="套餐名称" prop="packageName">
        <el-input v-model="queryParams.packageName" placeholder="请输入套餐名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="业务类型" prop="bizType">
        <el-select v-model="queryParams.bizType" placeholder="全部" clearable style="width:120px"><el-option v-for="b in bizOptions" :key="b.value" :label="b.label" :value="b.value" /></el-select>
      </el-form-item>
      <el-form-item label="上架状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:120px"><el-option label="上架" value="0" /><el-option label="下架" value="1" /></el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:package:add']">新增套餐</el-button></el-col>
      <el-col :span="1.5"><el-button plain icon="Odometer" @click="trialVisible = true">匹配试算</el-button></el-col>
      <el-col :span="1.5"><span class="list-tip">小程序团购套餐只能用储值支付；结束台位时按实际开台时长自动匹配拼豆套餐，美甲套餐由店员手动选择</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="packages">
      <el-table-column label="套餐名称" prop="packageName" min-width="150" />
      <el-table-column label="业务类型" width="90" align="center"><template #default="scope">{{ bizLabel(scope.row.bizType) }}</template></el-table-column>
      <el-table-column label="匹配方式" width="110" align="center">
        <template #default="scope">{{ scope.row.matchType === 'DURATION' ? `按时长 ${scope.row.durationMinutes} 分钟` : '手动选择' }}</template>
      </el-table-column>
      <el-table-column label="储值价" width="100" align="right"><template #default="scope">¥{{ money(scope.row.storedPrice) }}</template></el-table-column>
      <el-table-column label="参考平台价" width="110" align="right"><template #default="scope">{{ scope.row.platformPrice == null ? '—' : '¥' + money(scope.row.platformPrice) }}</template></el-table-column>
      <el-table-column label="积分" prop="points" width="80" align="center" />
      <el-table-column label="排序" prop="sortOrder" width="70" align="center" />
      <el-table-column label="上架" width="80" align="center">
        <template #default="scope"><el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="small">{{ scope.row.status === '0' ? '上架' : '下架' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="更新时间" width="170"><template #default="scope">{{ scope.row.updateTime || scope.row.createTime }}</template></el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-hasPermi="['craft:package:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['craft:package:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="open" :title="form.packageId ? '修改套餐' : '新增套餐'" width="600px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="套餐名称" prop="packageName"><el-input v-model="form.packageName" maxlength="50" placeholder="如：拼豆 2 小时" /></el-form-item>
        <el-form-item label="业务类型" prop="bizType">
          <el-radio-group v-model="form.bizType" @change="onBizChange"><el-radio v-for="b in bizOptions" :key="b.value" :value="b.value">{{ b.label }}</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="匹配方式" prop="matchType">
          <el-radio-group v-model="form.matchType"><el-radio value="DURATION">按时长自动匹配</el-radio><el-radio value="MANUAL">店员手动选择</el-radio></el-radio-group>
          <div class="form-tip">拼豆台位结束时按实际时长自动匹配；美甲等不按时长计费的服务选「手动选择」</div>
        </el-form-item>
        <el-form-item v-if="form.matchType === 'DURATION'" label="套餐时长" prop="durationMinutes">
          <el-input-number v-model="form.durationMinutes" :min="1" :max="1440" :precision="0" /> <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item label="储值价" prop="storedPrice"><el-input-number v-model="form.storedPrice" :min="0" :precision="2" :step="1" /> <span class="unit">元，用余额支付时扣减</span></el-form-item>
        <el-form-item label="参考平台价" prop="platformPrice"><el-input-number v-model="form.platformPrice" :min="0" :precision="2" :step="1" /> <span class="unit">元，选填，用于展示「储值比平台省」</span></el-form-item>
        <el-form-item label="积分" prop="points"><el-input-number v-model="form.points" :min="0" :precision="0" /></el-form-item>
        <el-form-item label="说明" prop="description"><el-input v-model="form.description" type="textarea" :rows="2" maxlength="500" show-word-limit /></el-form-item>
        <el-form-item label="封面" prop="cover"><image-upload v-model="form.cover" :limit="1" /></el-form-item>
        <el-form-item label="排序" prop="sortOrder"><el-input-number v-model="form.sortOrder" :min="0" :precision="0" /></el-form-item>
        <el-form-item label="上架" prop="status"><el-switch v-model="form.status" active-value="0" inactive-value="1" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="open = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button></template>
    </el-dialog>

    <el-dialog v-model="trialVisible" title="匹配试算" width="420px" append-to-body>
      <el-form label-width="90px" @submit.prevent>
        <el-form-item label="开台时长"><el-input-number v-model="trialMinutes" :min="0" :max="2880" :precision="0" /> <span class="unit">分钟</span></el-form-item>
        <el-form-item label="匹配结果">
          <span v-if="trialResult === undefined" class="unit">输入时长后点击试算</span>
          <el-tag v-else-if="trialResult" type="success">{{ trialResult.packageName }} · ¥{{ money(trialResult.storedPrice) }} · {{ trialResult.points }} 积分</el-tag>
          <el-tag v-else type="info">不匹配（低于最短计分时长或没有上架的拼豆套餐）</el-tag>
        </el-form-item>
      </el-form>
      <template #footer><el-button type="primary" @click="runTrial">试算</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftPackage">
import { listPackage, addPackage, updatePackage, delPackage, matchPackage } from '@/api/craft/package'

const { proxy } = getCurrentInstance()
const bizOptions = [{ value: 'BEAD', label: '拼豆' }, { value: 'NAIL', label: '美甲' }]
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const open = ref(false)
const total = ref(0)
const packages = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, packageName: undefined, bizType: undefined, status: undefined })
const form = ref({})
const trialVisible = ref(false)
const trialMinutes = ref(60)
const trialResult = ref(undefined)
const rules = {
  packageName: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
  durationMinutes: [{ required: true, message: '请输入套餐时长', trigger: 'blur' }],
  storedPrice: [{ required: true, message: '请输入储值价', trigger: 'blur' }],
  points: [{ required: true, message: '请输入积分', trigger: 'blur' }]
}

function bizLabel(value) { return bizOptions.find(b => b.value === value)?.label || value }
function money(value) { return Number(value || 0).toFixed(2) }
function getList() { loading.value = true; listPackage(queryParams).then(res => { packages.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }
function onBizChange(value) { form.value.matchType = value === 'NAIL' ? 'MANUAL' : 'DURATION' }
function handleAdd() {
  form.value = { packageId: undefined, packageName: '', bizType: 'BEAD', matchType: 'DURATION', durationMinutes: 60, storedPrice: 0, platformPrice: undefined, points: 0, description: '', cover: '', sortOrder: 0, status: '0' }
  open.value = true
  nextTick(() => proxy.$refs.formRef?.clearValidate())
}
function handleEdit(row) {
  form.value = { ...row, platformPrice: row.platformPrice ?? undefined }
  open.value = true
  nextTick(() => proxy.$refs.formRef?.clearValidate())
}
function submitForm() {
  proxy.$refs.formRef.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      const data = { ...form.value, platformPrice: form.value.platformPrice ?? null }
      await (data.packageId ? updatePackage(data) : addPackage(data))
      proxy.$modal.msgSuccess('保存成功')
      open.value = false
      getList()
    } finally {
      submitting.value = false
    }
  })
}
function handleDelete(row) {
  proxy.$modal.confirm(`确定删除套餐“${row.packageName}”吗？已完成的消费单保留当时的套餐快照，不受影响。`).then(() => delPackage(row.packageId)).then(() => { proxy.$modal.msgSuccess('删除成功'); getList() }).catch(() => {})
}
async function runTrial() {
  const res = await matchPackage(trialMinutes.value || 0)
  trialResult.value = res.data.package || null
}
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.form-tip { width: 100%; color: #909399; font-size: 12px; line-height: 18px; }
.unit { margin-left: 8px; color: #909399; font-size: 12px; }
</style>
