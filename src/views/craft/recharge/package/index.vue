<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:recharge:add']">新增套餐</el-button></el-col>
      <el-col :span="1.5"><span class="list-tip">只支持按套餐充值。充值金额计入本金（可申请提现），赠送金额和赠送积分不可提现；会员提现时按比例扣回赠送积分</span></el-col>
      <right-toolbar :search="false" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="充值金额" width="120" align="right"><template #default="scope">¥{{ money(scope.row.amount) }}</template></el-table-column>
      <el-table-column label="赠送金额" width="120" align="right"><template #default="scope">{{ Number(scope.row.giftAmount) ? '¥' + money(scope.row.giftAmount) : '—' }}</template></el-table-column>
      <el-table-column label="赠送积分" width="100" align="center"><template #default="scope">{{ scope.row.giftPoints || '—' }}</template></el-table-column>
      <el-table-column label="角标" prop="badge" width="100" align="center" />
      <el-table-column label="活动时间" min-width="220">
        <template #default="scope">{{ scope.row.startTime || '不限' }} 至 {{ scope.row.endTime || '不限' }}</template>
      </el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="70" align="center" />
      <el-table-column label="状态" width="100" align="center">
        <template #default="scope"><el-tag :type="state(scope.row).type" size="small">{{ state(scope.row).label }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-hasPermi="['craft:recharge:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['craft:recharge:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="open" :title="form.packageId ? '修改充值套餐' : '新增充值套餐'" width="560px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="充值金额" prop="amount"><el-input-number v-model="form.amount" :min="1" :precision="2" :step="50" /> <span class="unit">元，计入本金</span></el-form-item>
        <el-form-item label="赠送金额" prop="giftAmount"><el-input-number v-model="form.giftAmount" :min="0" :precision="2" :step="10" /> <span class="unit">元，不可提现</span></el-form-item>
        <el-form-item label="赠送积分" prop="giftPoints"><el-input-number v-model="form.giftPoints" :min="0" :precision="0" :step="10" /></el-form-item>
        <el-form-item label="角标" prop="badge"><el-input v-model="form.badge" maxlength="20" placeholder="如：热门、限时" style="width:200px" /></el-form-item>
        <el-form-item label="活动时间">
          <el-date-picker v-model="timeRange" type="datetimerange" value-format="YYYY-MM-DD HH:mm:ss" start-placeholder="开始（不填不限）" end-placeholder="结束（不填不限）" style="width:100%" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder"><el-input-number v-model="form.sortOrder" :min="0" :precision="0" /></el-form-item>
        <el-form-item label="上架" prop="status"><el-switch v-model="form.status" active-value="0" inactive-value="1" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="open = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftRechargePackage">
import { listRechargePackage, addRechargePackage, updateRechargePackage, delRechargePackage } from '@/api/craft/recharge'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const submitting = ref(false)
const open = ref(false)
const total = ref(0)
const list = ref([])
const form = ref({})
const timeRange = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10 })
const rules = { amount: [{ required: true, message: '请输入充值金额', trigger: 'blur' }] }

function money(value) { return Number(value || 0).toFixed(2) }
/** 展示状态：上架后还要看活动时间 */
function state(row) {
  if (row.status !== '0') return { label: '已下架', type: 'info' }
  const now = Date.now()
  if (row.startTime && new Date(row.startTime.replace(/-/g, '/')).getTime() > now) return { label: '未开始', type: 'warning' }
  if (row.endTime && new Date(row.endTime.replace(/-/g, '/')).getTime() <= now) return { label: '已结束', type: 'info' }
  return { label: '展示中', type: 'success' }
}
function getList() { loading.value = true; listRechargePackage(queryParams).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleAdd() { form.value = { amount: 100, giftAmount: 0, giftPoints: 0, badge: '', sortOrder: 0, status: '0' }; timeRange.value = []; open.value = true }
function handleEdit(row) { form.value = { ...row }; timeRange.value = row.startTime || row.endTime ? [row.startTime, row.endTime] : []; open.value = true }
function submitForm() {
  proxy.$refs.formRef.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      const data = { ...form.value, startTime: timeRange.value?.[0] || null, endTime: timeRange.value?.[1] || null }
      await (data.packageId ? updateRechargePackage(data) : addRechargePackage(data))
      proxy.$modal.msgSuccess('保存成功')
      open.value = false
      getList()
    } finally {
      submitting.value = false
    }
  })
}
function handleDelete(row) {
  proxy.$modal.confirm(`确定删除充值 ${money(row.amount)} 元的套餐吗？已有充值订单保留当时的套餐快照。`).then(() => delRechargePackage(row.packageId)).then(() => { proxy.$modal.msgSuccess('删除成功'); getList() }).catch(() => {})
}
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.unit { margin-left: 8px; color: #909399; font-size: 12px; }
</style>
