<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="标题" prop="title">
        <el-input v-model="queryParams.title" placeholder="请输入标题" clearable @keyup.enter="handleQuery" />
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
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:banner:add']">新增轮播图</el-button></el-col>
      <el-col :span="1.5"><span class="list-tip">小程序首页按排序号从小到大展示「展示中」的轮播图，最多 10 张</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="banners">
      <el-table-column label="预览" width="230" align="center">
        <template #default="scope">
          <div class="mini-banner small" :style="bannerStyle(scope.row)">
            <span v-if="scope.row.tag" class="mini-tag">{{ scope.row.tag }}</span>
            <div class="mini-body"><strong>{{ scope.row.title }}</strong><small>{{ scope.row.subTitle }}</small></div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="标题" prop="title" min-width="160" show-overflow-tooltip />
      <el-table-column label="跳转" min-width="150" show-overflow-tooltip><template #default="scope">{{ linkText(scope.row) }}</template></el-table-column>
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
      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="Edit" @click="handleEdit(scope.row)" v-hasPermi="['craft:banner:edit']">编辑</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['craft:banner:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="open" :title="title" width="760px" append-to-body>
      <div class="form-layout">
        <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" class="form-main">
          <el-form-item label="标题" prop="title"><el-input v-model="form.title" maxlength="50" show-word-limit placeholder="例如：新店开业 全场 8 折" /></el-form-item>
          <el-form-item label="副标题" prop="subTitle"><el-input v-model="form.subTitle" maxlength="100" show-word-limit placeholder="选填，显示在标题下方" /></el-form-item>
          <el-form-item label="角标" prop="tag"><el-input v-model="form.tag" maxlength="4" show-word-limit placeholder="选填，如：热、荐、惠" style="width:200px" /></el-form-item>
          <el-form-item label="背景图片" prop="imageUrl">
            <image-upload v-model="form.imageUrl" :limit="1" :file-size="2" :file-type="['png', 'jpg', 'jpeg']" />
            <div class="form-tip">建议尺寸 702×280（约 2.5:1）。不上传图片时使用下方渐变色作为背景</div>
          </el-form-item>
          <el-form-item label="渐变色">
            <el-color-picker v-model="form.bgStart" :predefine="predefineColors" />
            <span class="color-sep">→</span>
            <el-color-picker v-model="form.bgEnd" :predefine="predefineColors" />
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
        <div class="form-preview">
          <div class="preview-label">小程序预览</div>
          <div class="mini-banner" :style="bannerStyle(form)">
            <span v-if="form.tag" class="mini-tag">{{ form.tag }}</span>
            <div class="mini-body"><strong>{{ form.title || '标题' }}</strong><small>{{ form.subTitle }}</small></div>
          </div>
        </div>
      </div>
      <template #footer><el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button><el-button @click="open = false">取消</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftBanner">
import { listBanner, getBanner, addBanner, updateBanner, changeBannerStatus, deleteBanner, MINI_PAGES, displayState } from '@/api/craft/content'
import { checkPermi } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const baseUrl = import.meta.env.VITE_APP_BASE_API
const loading = ref(false)
const submitting = ref(false)
const showSearch = ref(true)
const open = ref(false)
const title = ref('')
const total = ref(0)
const banners = ref([])
const formRef = ref()
const canEdit = checkPermi(['craft:banner:edit'])
const predefineColors = ['#4DA3FF', '#007AFF', '#2D6CDF', '#6BB6FF', '#66B5FF', '#8FD3F4', '#D6E8FF', '#0F2A50']
const queryParams = reactive({ pageNum: 1, pageSize: 10, title: undefined, status: undefined })
const defaults = () => ({ bannerId: undefined, title: '', subTitle: '', tag: '', imageUrl: '', bgStart: '#4DA3FF', bgEnd: '#007AFF', linkType: 'NONE', linkUrl: '', sortOrder: 0, status: '0', startTime: null, endTime: null })
const form = reactive(defaults())
const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  linkUrl: [{ required: true, message: '请选择跳转页面', trigger: 'change' }, { pattern: /^\/pages\//, message: '页面路径需以 /pages/ 开头', trigger: 'change' }]
}

// 与小程序首页轮播卡片的渲染方式一致：有图片用图片，否则用渐变色
function bannerStyle(row) {
  if (row.imageUrl) return { backgroundImage: `url(${baseUrl + row.imageUrl})`, backgroundSize: 'cover', backgroundPosition: 'center' }
  return { background: `linear-gradient(135deg, ${row.bgStart || '#4DA3FF'} 0%, ${row.bgEnd || '#007AFF'} 100%)` }
}
function linkText(row) {
  if (row.linkType !== 'PAGE') return '不跳转'
  const page = MINI_PAGES.find(p => p.value === row.linkUrl)
  return page ? page.label : row.linkUrl
}
function getList() { loading.value = true; listBanner(queryParams).then(res => { banners.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); handleQuery() }
function reset() { Object.assign(form, defaults()); proxy.resetForm('formRef') }
function handleAdd() { reset(); title.value = '新增轮播图'; open.value = true }
function handleEdit(row) { reset(); getBanner(row.bannerId).then(res => { Object.assign(form, res.data); title.value = '编辑轮播图'; open.value = true }) }
function submitForm() {
  formRef.value.validate(async valid => {
    if (!valid) return
    form.startTime = form.startTime || null
    form.endTime = form.endTime || null
    if (form.startTime && form.endTime && form.endTime <= form.startTime) return proxy.$modal.msgError('结束时间必须晚于开始时间')
    form.bgStart = form.bgStart || '#4DA3FF'
    form.bgEnd = form.bgEnd || '#007AFF'
    submitting.value = true
    try { await (form.bannerId ? updateBanner(form) : addBanner(form)); proxy.$modal.msgSuccess('保存成功'); open.value = false; getList() } finally { submitting.value = false }
  })
}
function handleStatusChange(row) {
  const text = row.status === '0' ? '上架' : '下架'
  proxy.$modal.confirm(`确定${text}轮播图“${row.title}”吗？`).then(() => changeBannerStatus(row.bannerId, row.status)).then(() => proxy.$modal.msgSuccess(text + '成功')).catch(() => { row.status = row.status === '0' ? '1' : '0' })
}
function handleDelete(row) { proxy.$modal.confirm(`确定删除轮播图“${row.title}”吗？`).then(() => deleteBanner(row.bannerId)).then(() => { proxy.$modal.msgSuccess('删除成功'); getList() }) }
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.time-cell { font-size: 12px; line-height: 18px; color: #606266; }
.form-layout { display: flex; gap: 20px; }
.form-main { flex: 1; min-width: 0; }
.form-preview { width: 220px; flex-shrink: 0; }
.preview-label { margin-bottom: 8px; color: #909399; font-size: 12px; }
.form-tip { width: 100%; color: #909399; font-size: 12px; line-height: 18px; }
.form-tip.inline { width: auto; margin-left: 10px; }
.color-sep { margin: 0 10px; color: #909399; }
/* 按小程序 702×280rpx 的比例缩放 */
.mini-banner { position: relative; width: 220px; height: 88px; padding: 10px; border-radius: 8px; color: #fff; overflow: hidden; box-sizing: border-box; text-align: left; }
.mini-banner.small { width: 200px; height: 80px; margin: 0 auto; }
.mini-tag { display: inline-block; padding: 0 6px; font-size: 11px; line-height: 16px; background: rgba(255, 255, 255, .25); border-radius: 8px; }
.mini-body { position: absolute; left: 10px; right: 10px; bottom: 10px; }
.mini-body strong { display: block; font-size: 13px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.mini-body small { display: block; margin-top: 3px; font-size: 10px; opacity: .9; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
</style>
