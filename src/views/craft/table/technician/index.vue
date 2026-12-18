<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch">
      <el-form-item label="美甲师姓名" prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入姓名或艺名" clearable style="width: 180px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="在岗状态" prop="enabled">
        <el-select v-model="queryParams.enabled" placeholder="全部" clearable style="width: 120px">
          <el-option label="在岗可约" :value="true" />
          <el-option label="休假停用" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:technician:edit']">新增美甲师</el-button>
      </el-col>
      <el-col :span="1.5">
        <span class="list-tip">在岗美甲师会在小程序「美甲预约」及后台美甲开台/确认弹窗中展示</span>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column label="头像" width="76" align="center">
        <template #default="s">
          <image-preview v-if="s.row.avatar" :src="s.row.avatar" :width="44" :height="44" />
          <el-avatar v-else :size="40">{{ (s.row.name || '美').slice(0, 1) }}</el-avatar>
        </template>
      </el-table-column>
      <el-table-column label="姓名 / 艺名" prop="name" width="130" />
      <el-table-column label="头衔 / 级别" prop="title" width="130">
        <template #default="s">{{ s.row.title || '—' }}</template>
      </el-table-column>
      <el-table-column label="擅长风格 / 项目" prop="specialty" min-width="200" show-overflow-tooltip>
        <template #default="s">{{ s.row.specialty || '—' }}</template>
      </el-table-column>
      <el-table-column label="联系电话（仅后台可见）" prop="phone" width="150" align="center">
        <template #default="s">{{ s.row.phone || '—' }}</template>
      </el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="80" align="center" />
      <el-table-column label="在岗状态" width="110" align="center">
        <template #default="s">
          <el-tag :type="s.row.enabled ? 'success' : 'info'" size="small">{{ s.row.enabled ? '在岗可约' : '休假停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="备注" prop="remark" min-width="140" show-overflow-tooltip>
        <template #default="s">{{ s.row.remark || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center" fixed="right">
        <template #default="s">
          <el-button link type="primary" icon="Edit" @click="handleEdit(s.row)" v-hasPermi="['craft:technician:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(s.row)" v-hasPermi="['craft:technician:edit']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog v-model="open" :title="form.technicianId ? '编辑美甲师' : '新增美甲师'" width="520px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="姓名/艺名" prop="name">
          <el-input v-model="form.name" maxlength="30" placeholder="如：小桃 / Mia" />
        </el-form-item>
        <el-form-item label="头衔/级别" prop="title">
          <el-input v-model="form.title" maxlength="30" placeholder="如：高级美甲师 / 店长" />
        </el-form-item>
        <el-form-item label="擅长风格" prop="specialty">
          <el-input v-model="form.specialty" maxlength="120" placeholder="如：猫眼、纯欲风、日式手绘、穿戴甲定制" />
        </el-form-item>
        <el-form-item label="头像照片" prop="avatar">
          <image-upload v-model="form.avatar" :limit="1" />
        </el-form-item>
        <el-form-item label="联系电话" prop="phone">
          <el-input v-model="form.phone" maxlength="20" placeholder="仅门店内部查看，小程序不展示" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="在岗状态" prop="enabled">
          <el-switch v-model="form.enabled" active-text="在岗可约" inactive-text="休假停用" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" placeholder="排班说明或其他备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftNailTechnician">
import { addTechnician, delTechnician, listTechnician, updateTechnician } from '@/api/craft/technician'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const open = ref(false)
const total = ref(0)
const list = ref([])
const formRef = ref()

const queryParams = reactive({ pageNum: 1, pageSize: 10, name: undefined, enabled: undefined })
const form = ref({})
const rules = {
  name: [{ required: true, message: '请填写美甲师姓名或艺名', trigger: 'blur' }]
}

function getList() {
  loading.value = true
  listTechnician(queryParams).then(res => {
    list.value = res.rows || []
    total.value = res.total || 0
  }).finally(() => { loading.value = false })
}

function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }

function handleAdd() {
  form.value = { technicianId: undefined, name: '', title: '', specialty: '', avatar: '', phone: '', sortOrder: 0, enabled: true, remark: '' }
  open.value = true
}

function handleEdit(row) {
  form.value = { ...row }
  open.value = true
}

function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    const req = form.value.technicianId ? updateTechnician(form.value) : addTechnician(form.value)
    req.then(() => {
      proxy.$modal.msgSuccess(form.value.technicianId ? '修改成功' : '新增成功')
      open.value = false
      getList()
    }).finally(() => { submitting.value = false })
  })
}

function handleDelete(row) {
  proxy.$modal.confirm(`确定删除美甲师「${row.name}」吗？历史预约和开台记录不受影响。`).then(() => delTechnician(row.technicianId)).then(() => {
    proxy.$modal.msgSuccess('已删除')
    getList()
  }).catch(() => {})
}

getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
</style>
