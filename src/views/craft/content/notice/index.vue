<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="公告内容" prop="content">
        <el-input v-model="queryParams.content" placeholder="请输入公告内容" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="上架状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width:120px"><el-option label="上架" value="0" /><el-option label="下架" value="1" /></el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:notice:add']">新增公告</el-button></el-col>
      <el-col :span="1.5"><span class="list-tip">小程序首页按排序号从小到大轮流滚动「展示中」的公告，最多 10 条</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="notices">
      <el-table-column label="公告内容" prop="content" min-width="280" show-overflow-tooltip />
      <el-table-column label="跳转" min-width="140" show-overflow-tooltip><template #default="scope">{{ linkText(scope.row) }}</template></el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="70" align="center" />
      <el-table-column label="展示时间" width="200">
        <template #default="scope"><div class="time-cell">{{ scope.row.startTime || '不限' }}<br />至 {{ scope.row.endTime || '不限' }}</div></template>
      </el-table-column>
      <el-table-column label="上架" width="80" align="center">
        <template #default="scope">
          <el-switch v-model="scope.row.status" active-value="0" inactive-value="1" :disabled="!canEdit" @change="handleStatusChange(scope.row)" />
        </template>
      </el-table-column>
      <el-table-column label="展示状态" width="100" align="center">
        <template #default="scope"><el-tag :type="displayState(scope.row).type" size="small">{{ displayState(scope.row).label }}</el-tag></template>
      </el-table-column>
      <el-table-column label="更新时间" width="170"><template #default="scope">{{ scope.row.updateTime || scope.row.createTime }}</template></el-table-column>
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-hasPermi="['craft:notice:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['craft:notice:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="open" :title="title" width="620px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="公告内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="3" maxlength="100" show-word-limit placeholder="例如：【新店活动】开业首周，全场拼豆耗材 8 折" />
          <div class="form-tip">首页公告栏只显示一行，过长会被截断，建议 30 字以内</div>
        </el-form-item>
        <el-form-item label="点击跳转" prop="linkType">
          <el-radio-group v-model="form.linkType"><el-radio value="NONE">不跳转</el-radio><el-radio value="PAGE">小程序页面</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.linkType === 'PAGE'" label="跳转页面" prop="linkUrl">
          <el-select v-model="form.linkUrl" filterable allow-create default-first-option placeholder="选择页面，或输入 /pages/ 开头的路径" style="width:100%">
            <el-option v-for="p in MINI_PAGES" :key="p.value" :label="`${p.label}（${p.value}）`" :value="p.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="展示时间">
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="开始时间（不限）" style="width:48%" />
          <span class="color-sep">至</span>
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="结束时间（不限）" style="width:44%" />
          <div class="form-tip">都不填表示长期展示；到期后小程序自动不再显示</div>
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder"><el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" /><span class="form-tip inline">越小越靠前</span></el-form-item>
        <el-form-item label="上架" prop="status"><el-switch v-model="form.status" active-value="0" inactive-value="1" active-text="上架" inactive-text="下架" /></el-form-item>
      </el-form>
      <template #footer><el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button><el-button @click="open = false">取消</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftNotice">
import { listNotice, getNotice, addNotice, updateNotice, changeNoticeStatus, deleteNotice, MINI_PAGES, displayState } from '@/api/craft/content'
import { checkPermi } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const open = ref(false)
const title = ref('')
const total = ref(0)
const notices = ref([])
const formRef = ref()
const canEdit = checkPermi(['craft:notice:edit'])
const queryParams = reactive({ pageNum: 1, pageSize: 10, content: undefined, status: undefined })
const defaults = () => ({ noticeId: undefined, content: '', linkType: 'NONE', linkUrl: '', sortOrder: 0, status: '0', startTime: null, endTime: null })
const form = reactive(defaults())
const rules = {
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }],
  linkUrl: [{ required: true, message: '请选择跳转页面', trigger: 'change' }, { pattern: /^\/pages\//, message: '页面路径需以 /pages/ 开头', trigger: 'change' }]
}

function linkText(row) {
  if (row.linkType !== 'PAGE') return '不跳转'
  const page = MINI_PAGES.find(p => p.value === row.linkUrl)
  return page ? page.label : row.linkUrl
}
function getList() { loading.value = true; listNotice(queryParams).then(res => { notices.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }
function reset() { Object.assign(form, defaults()); proxy.resetForm('formRef') }
function handleAdd() { reset(); title.value = '新增公告'; open.value = true }
function handleEdit(row) { reset(); getNotice(row.noticeId).then(res => { Object.assign(form, res.data); title.value = '编辑公告'; open.value = true }) }
function submitForm() {
  formRef.value.validate(async valid => {
    if (!valid) return
    form.startTime = form.startTime || null
    form.endTime = form.endTime || null
    if (form.startTime && form.endTime && form.endTime <= form.startTime) return proxy.$modal.msgError('结束时间必须晚于开始时间')
    submitting.value = true
    try { await (form.noticeId ? updateNotice(form) : addNotice(form)); proxy.$modal.msgSuccess('保存成功'); open.value = false; getList() } finally { submitting.value = false }
  })
}
function handleStatusChange(row) {
  const text = row.status === '0' ? '上架' : '下架'
  proxy.$modal.confirm(`确定${text}该公告吗？`).then(() => changeNoticeStatus(row.noticeId, row.status)).then(() => proxy.$modal.msgSuccess(text + '成功')).catch(() => { row.status = row.status === '0' ? '1' : '0' })
}
function handleDelete(row) { proxy.$modal.confirm('确定删除该公告吗？').then(() => deleteNotice(row.noticeId)).then(() => { proxy.$modal.msgSuccess('删除成功'); getList() }) }
getList()
</script>

<style scoped>
:deep(.el-input-number) { width: 160px; }
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.time-cell { font-size: 12px; line-height: 18px; color: #606266; }
.form-tip { width: 100%; color: #909399; font-size: 12px; line-height: 18px; }
.form-tip.inline { width: auto; margin-left: 10px; }
.color-sep { margin: 0 10px; color: #909399; }
</style>
