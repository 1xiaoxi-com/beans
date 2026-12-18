<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="购买物品" prop="itemName">
        <el-input v-model="queryParams.itemName" placeholder="请输入物品名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="店铺名称" prop="storeName">
        <el-input v-model="queryParams.storeName" placeholder="请输入店铺名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="店铺类型" prop="storeType">
        <el-select v-model="queryParams.storeType" placeholder="全部类型" clearable style="width:140px"><el-option label="手作店" value="CRAFT" /><el-option label="美甲店" value="NAIL" /></el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="12" class="summary-row">
      <el-col :xs="24" :sm="8"><div class="summary-item"><span>手作店支出</span><strong>¥ {{ formatMoney(summary.craftAmount) }}</strong></div></el-col>
      <el-col :xs="24" :sm="8"><div class="summary-item"><span>美甲店支出</span><strong>¥ {{ formatMoney(summary.nailAmount) }}</strong></div></el-col>
      <el-col :xs="24" :sm="8"><div class="summary-item"><span>总支出</span><strong>¥ {{ formatMoney(summary.totalAmount) }}</strong></div></el-col>
    </el-row>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:product:inbound:add']">新增记录</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['craft:product:inbound:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="records">
      <el-table-column label="购买物品" prop="itemName" min-width="180" />
      <el-table-column label="店铺名称" prop="storeName" min-width="180" />
      <el-table-column label="店铺类型" prop="storeType" width="110" align="center"><template #default="scope">{{ scope.row.storeType === 'NAIL' ? '美甲店' : '手作店' }}</template></el-table-column>
      <el-table-column label="数量" prop="quantity" width="110" align="center" />
      <el-table-column label="总金额" prop="totalAmount" width="130" align="right"><template #default="scope">¥ {{ formatMoney(scope.row.totalAmount) }}</template></el-table-column>
      <el-table-column label="购买时间" prop="purchaseTime" width="180" />
      <el-table-column label="备注" prop="remark" min-width="180" show-overflow-tooltip />
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-hasPermi="['craft:product:inbound:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['craft:product:inbound:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="open" :title="title" width="560px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="购买物品" prop="itemName"><el-input v-model="form.itemName" placeholder="例如：拼豆、甲油胶、展示盒" /></el-form-item>
        <el-form-item label="店铺名称" prop="storeName"><el-input v-model="form.storeName" placeholder="请输入购买店铺名称" /></el-form-item>
        <el-form-item label="店铺类型" prop="storeType"><el-radio-group v-model="form.storeType"><el-radio value="CRAFT">手作店</el-radio><el-radio value="NAIL">美甲店</el-radio></el-radio-group></el-form-item>
        <el-form-item label="购买数量" prop="quantity"><el-input-number v-model="form.quantity" :min="0.001" :precision="3" controls-position="right" /></el-form-item>
        <el-form-item label="总金额" prop="totalAmount"><el-input-number v-model="form.totalAmount" :min="0" :precision="2" controls-position="right" /></el-form-item>
        <el-form-item label="购买时间" prop="purchaseTime"><el-date-picker v-model="form.purchaseTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" placeholder="选填" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button><el-button @click="open=false">取消</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftInbound">
import { listInbound, getInboundSummary, getInbound, addInbound, updateInbound, deleteInbound } from '@/api/craft/product/inbound'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const open = ref(false)
const title = ref('')
const total = ref(0)
const records = ref([])
const summary = reactive({ craftAmount: 0, nailAmount: 0, totalAmount: 0 })
const formRef = ref()
const queryParams = reactive({ pageNum: 1, pageSize: 10, itemName: undefined, storeName: undefined, storeType: undefined })
const form = reactive({ inboundId: undefined, itemName: '', storeName: '', storeType: 'CRAFT', quantity: 1, totalAmount: 0, purchaseTime: '', remark: '' })
const rules = {
  itemName: [{ required: true, message: '请输入购买物品', trigger: 'blur' }],
  storeName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  storeType: [{ required: true, message: '请选择店铺类型', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入购买数量', trigger: 'change' }],
  totalAmount: [{ required: true, message: '请输入总金额', trigger: 'change' }],
  purchaseTime: [{ required: true, message: '请选择购买时间', trigger: 'change' }]
}

function getList() { loading.value = true; Promise.all([listInbound(queryParams), getInboundSummary()]).then(([listRes, summaryRes]) => { records.value = listRes.rows; total.value = listRes.total; Object.assign(summary, summaryRes.data) }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }
function reset() { Object.assign(form, { inboundId: undefined, itemName: '', storeName: '', storeType: 'CRAFT', quantity: 1, totalAmount: 0, purchaseTime: proxy.parseTime(new Date()), remark: '' }); proxy.resetForm('formRef') }
function handleAdd() { reset(); title.value = '新增购买记录'; open.value = true }
function handleEdit(row) { reset(); getInbound(row.inboundId).then(res => { Object.assign(form, res.data); title.value = '编辑购买记录'; open.value = true }) }
function submitForm() { formRef.value.validate(async valid => { if (!valid) return; submitting.value = true; try { await (form.inboundId ? updateInbound(form) : addInbound(form)); proxy.$modal.msgSuccess('保存成功'); open.value = false; getList() } finally { submitting.value = false } }) }
function handleDelete(row) { proxy.$modal.confirm(`确定删除“${row.itemName}”的购买记录吗？`).then(() => deleteInbound(row.inboundId)).then(() => { proxy.$modal.msgSuccess('删除成功'); getList() }) }
function handleExport() { proxy.download('craft/product/inbound/export', { ...queryParams }, `购买记录_${Date.now()}.xlsx`) }
function formatMoney(value) { return Number(value || 0).toFixed(2) }
getList()
</script>

<style scoped>
:deep(.el-input-number) { width: 100%; }
.summary-row { margin-bottom: 18px; }
.summary-item { min-height: 76px; padding: 14px 18px; border: 1px solid #dcdfe6; border-radius: 6px; background: #fff; display: flex; flex-direction: column; justify-content: center; }
.summary-item span { color: #606266; font-size: 13px; }
.summary-item strong { margin-top: 7px; color: #303133; font-size: 22px; font-weight: 600; }
@media (max-width: 768px) { .summary-row .el-col { margin-bottom: 10px; } }
</style>
