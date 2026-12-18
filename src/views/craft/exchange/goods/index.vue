<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:exchange:add']">新增商品</el-button></el-col>
      <el-col :span="1.5"><el-button plain icon="Refresh" @click="getList">刷新</el-button></el-col>
      <el-col :span="6"><el-input v-model="queryParams.name" placeholder="商品名称" clearable @keyup.enter="getList" /></el-col>
      <el-col :span="4">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable @change="getList">
          <el-option label="上架" value="0" />
          <el-option label="下架" value="1" />
        </el-select>
      </el-col>
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="图片" width="80" align="center">
        <template #default="scope"><el-image v-if="scope.row.image" :src="imgUrl(scope.row.image)" :preview-src-list="[imgUrl(scope.row.image)]" preview-teleported style="width:44px;height:44px;border-radius:6px" fit="cover" /><span v-else class="sub">—</span></template>
      </el-table-column>
      <el-table-column label="商品名称" prop="name" min-width="140" />
      <el-table-column label="所需积分" prop="points" width="100" align="right" />
      <el-table-column label="库存" width="90" align="right">
        <template #default="scope"><span :class="{ 'stock-empty': scope.row.stock <= 0 }">{{ scope.row.stock }}</span></template>
      </el-table-column>
      <el-table-column label="每人限兑" width="100" align="center">
        <template #default="scope">{{ scope.row.limitPerMember ? scope.row.limitPerMember + ' 件' : '不限' }}</template>
      </el-table-column>
      <el-table-column label="待领取" prop="pendingCount" width="90" align="center" />
      <el-table-column label="已领取" prop="pickedCount" width="90" align="center" />
      <el-table-column label="排序" prop="sortOrder" width="70" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope"><el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="small">{{ scope.row.status === '0' ? '上架' : '下架' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-hasPermi="['craft:exchange:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['craft:exchange:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="open" :title="form.goodsId ? '修改兑换商品' : '新增兑换商品'" width="560px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="商品名称" prop="name"><el-input v-model="form.name" maxlength="30" placeholder="如：钥匙扣、展示盒、磁铁" /></el-form-item>
        <el-form-item label="商品图片"><image-upload v-model="form.image" :limit="1" /></el-form-item>
        <el-form-item label="所需积分" prop="points"><el-input-number v-model="form.points" :min="1" :precision="0" :step="50" /></el-form-item>
        <el-form-item label="库存" prop="stock"><el-input-number v-model="form.stock" :min="0" :precision="0" /></el-form-item>
        <el-form-item label="每人限兑" prop="limitPerMember"><el-input-number v-model="form.limitPerMember" :min="0" :precision="0" /> <span class="unit">件，0 为不限</span></el-form-item>
        <el-form-item label="排序" prop="sortOrder"><el-input-number v-model="form.sortOrder" :min="0" :precision="0" /></el-form-item>
        <el-form-item label="上架" prop="status"><el-switch v-model="form.status" active-value="0" inactive-value="1" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="open = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftExchangeGoods">
import { listGoods, addGoods, updateGoods, delGoods } from '@/api/craft/exchange'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const submitting = ref(false)
const open = ref(false)
const total = ref(0)
const list = ref([])
const form = ref({})
const queryParams = reactive({ pageNum: 1, pageSize: 10, name: '', status: '' })
const rules = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  points: [{ required: true, message: '请输入所需积分', trigger: 'blur' }],
  stock: [{ required: true, message: '请输入库存', trigger: 'blur' }]
}

function imgUrl(path) { return !path ? '' : /^https?:/.test(path) ? path : import.meta.env.VITE_APP_BASE_API + path }
function getList() {
  loading.value = true
  listGoods(queryParams).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleAdd() { form.value = { name: '', image: '', points: 100, stock: 10, limitPerMember: 0, sortOrder: 0, status: '0' }; open.value = true }
function handleEdit(row) { form.value = { ...row }; open.value = true }
function submitForm() {
  proxy.$refs.formRef.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      await (form.value.goodsId ? updateGoods(form.value) : addGoods(form.value))
      proxy.$modal.msgSuccess('保存成功')
      open.value = false
      getList()
    } finally { submitting.value = false }
  })
}
function handleDelete(row) {
  proxy.$modal.confirm(`确定删除「${row.name}」吗？已兑换的订单保留当时的商品快照。`).then(() => delGoods(row.goodsId)).then(() => { proxy.$modal.msgSuccess('删除成功'); getList() }).catch(() => {})
}
getList()
</script>

<style scoped>
.mb8 { margin-bottom: 8px; }
.sub { color: #c0c4cc; }
.stock-empty { color: #f56c6c; }
.unit { margin-left: 8px; color: #909399; font-size: 12px; }
</style>
