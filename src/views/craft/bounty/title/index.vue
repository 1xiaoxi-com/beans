<template>
  <div class="app-container">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:title:edit']">新增称号</el-button></el-col>
      <el-col :span="1.5"><el-button plain icon="Medal" @click="openGrant(null)" v-hasPermi="['craft:title:grant']">授予指定称号</el-button></el-col>
      <el-col :span="1.5"><span class="list-tip">等级称号按累计悬赏经验值自动获得、只升不降；荣誉称号在榜单结算时授予前三名，名称里的 {period} 替换为「10月」「Q4」；指定称号由门店手动授予和收回</span></el-col>
      <right-toolbar :search="false" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="titles">
      <el-table-column label="称号" min-width="160"><template #default="s"><span class="title" :style="{ color: s.row.color, borderColor: s.row.color }">{{ s.row.name }}</span></template></el-table-column>
      <el-table-column label="类型" width="100" align="center"><template #default="s">{{ TYPE[s.row.type] }}</template></el-table-column>
      <el-table-column label="获得条件" min-width="220">
        <template #default="s">
          <template v-if="s.row.type === 'LEVEL'">累计经验值 ≥ {{ s.row.expThreshold }}</template>
          <template v-else-if="s.row.type === 'HONOR'">{{ s.row.period === 'MONTH' ? '月榜' : '季榜' }}{{ s.row.board === 'TAKER' ? '接单榜' : '发布榜' }}前三名，有效一个周期</template>
          <template v-else>门店授予，{{ s.row.validDays ? `有效 ${s.row.validDays} 天` : '永久有效' }}</template>
        </template>
      </el-table-column>
      <el-table-column label="持有人数" width="100" align="center"><template #default="s"><el-link type="primary" @click="openHolders(s.row)">{{ s.row.holderCount }}</el-link></template></el-table-column>
      <el-table-column label="状态" width="80" align="center"><template #default="s"><el-tag :type="s.row.status === '0' ? 'success' : 'info'" size="small">{{ s.row.status === '0' ? '启用' : '停用' }}</el-tag></template></el-table-column>
      <el-table-column label="排序" prop="sortOrder" width="70" align="center" />
      <el-table-column label="操作" width="200" align="center" fixed="right">
        <template #default="s">
          <el-button link type="primary" icon="Edit" @click="handleEdit(s.row)" v-hasPermi="['craft:title:edit']">编辑</el-button>
          <el-button v-if="s.row.type === 'ASSIGNED'" link type="success" @click="openGrant(s.row)" v-hasPermi="['craft:title:grant']">授予</el-button>
          <el-button link type="danger" icon="Delete" @click="handleDelete(s.row)" v-hasPermi="['craft:title:edit']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="open" :title="form.titleId ? '修改称号' : '新增称号'" width="520px" append-to-body>
      <el-form :model="form" label-width="90px">
        <el-form-item label="类型" required>
          <el-radio-group v-model="form.type" :disabled="!!form.titleId"><el-radio v-for="(label, value) in TYPE" :key="value" :value="value">{{ label }}</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" maxlength="30" :placeholder="form.type === 'HONOR' ? '如：{period}接单王' : '如：拼豆达人'" />
        </el-form-item>
        <el-form-item label="颜色" required><el-color-picker v-model="form.color" /></el-form-item>
        <el-form-item v-if="form.type === 'LEVEL'" label="经验门槛" required><el-input-number v-model="form.expThreshold" :min="0" :precision="0" :step="100" /></el-form-item>
        <template v-if="form.type === 'HONOR'">
          <el-form-item label="榜单" required><el-radio-group v-model="form.board"><el-radio value="TAKER">接单榜</el-radio><el-radio value="PUBLISHER">发布榜</el-radio></el-radio-group></el-form-item>
          <el-form-item label="周期" required><el-radio-group v-model="form.period"><el-radio value="MONTH">月榜</el-radio><el-radio value="QUARTER">季榜</el-radio></el-radio-group></el-form-item>
        </template>
        <el-form-item v-if="form.type === 'ASSIGNED'" label="有效天数"><el-input-number v-model="form.validDays" :min="0" :precision="0" /> <span class="sub">0 表示永久</span></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" :precision="0" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.status" active-value="0" inactive-value="1" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="open = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submit">确定</el-button></template>
    </el-dialog>

    <el-dialog v-model="grantVisible" title="授予指定称号" width="480px" append-to-body>
      <el-form label-width="70px">
        <el-form-item label="称号">
          <el-select v-model="grantTitleId" style="width:100%"><el-option v-for="t in assignable" :key="t.titleId" :label="t.name" :value="t.titleId" /></el-select>
        </el-form-item>
        <el-form-item label="会员"><member-picker v-model="grantMember" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="grantVisible = false">取消</el-button><el-button type="primary" :loading="submitting" :disabled="!grantMember || !grantTitleId" @click="submitGrant">授予</el-button></template>
    </el-dialog>

    <el-dialog v-model="holdersVisible" :title="`持有人 · ${holderTitle?.name}`" width="680px" append-to-body>
      <el-table :data="holders" size="small" empty-text="暂无持有人">
        <el-table-column label="会员" min-width="130"><template #default="s">{{ s.row.memberNickname || '微信用户' }}<div class="sub">{{ s.row.memberNo }}</div></template></el-table-column>
        <el-table-column label="称号名" prop="titleName" min-width="120" />
        <el-table-column label="获得时间" prop="grantTime" width="160" />
        <el-table-column label="过期时间" width="160"><template #default="s">{{ s.row.expireTime || '永久' }}</template></el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="s"><el-button v-if="s.row.type === 'ASSIGNED'" link type="danger" @click="handleRevoke(s.row)" v-hasPermi="['craft:title:grant']">收回</el-button></template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup name="CraftBountyTitle">
import { listTitle, saveTitle, deleteTitle, listMemberTitle, grantTitle, revokeTitle } from '@/api/craft/bounty'
import MemberPicker from '@/views/craft/table/components/MemberPicker.vue'

const { proxy } = getCurrentInstance()
const TYPE = { LEVEL: '等级称号', HONOR: '荣誉称号', ASSIGNED: '指定称号' }
const loading = ref(false)
const submitting = ref(false)
const titles = ref([])
const open = ref(false)
const form = ref({})
const grantVisible = ref(false)
const grantTitleId = ref(null)
const grantMember = ref(null)
const holdersVisible = ref(false)
const holderTitle = ref(null)
const holders = ref([])
const assignable = computed(() => titles.value.filter(t => t.type === 'ASSIGNED' && t.status === '0'))

function getList() { loading.value = true; listTitle().then(res => { titles.value = res.data }).finally(() => loading.value = false) }
function handleAdd() { form.value = { type: 'ASSIGNED', name: '', color: '#409EFF', expThreshold: 0, board: 'TAKER', period: 'MONTH', validDays: 0, sortOrder: 0, status: '0' }; open.value = true }
function handleEdit(row) { form.value = { ...row, validDays: row.validDays || 0 }; open.value = true }
async function submit() {
  if (!form.value.name?.trim()) return proxy.$modal.msgWarning('请填写称号名称')
  submitting.value = true
  try {
    await saveTitle({ ...form.value, name: form.value.name.trim(), validDays: form.value.validDays || null })
    proxy.$modal.msgSuccess('保存成功')
    open.value = false
    getList()
  } finally {
    submitting.value = false
  }
}
function handleDelete(row) { proxy.$modal.confirm(`确定删除称号「${row.name}」吗？已有会员获得的称号不能删除，可改为停用。`).then(() => deleteTitle(row.titleId)).then(() => { proxy.$modal.msgSuccess('已删除'); getList() }).catch(() => {}) }
function openGrant(row) { grantTitleId.value = row?.titleId || assignable.value[0]?.titleId || null; grantMember.value = null; grantVisible.value = true }
async function submitGrant() {
  submitting.value = true
  try {
    await grantTitle(grantMember.value.memberId, grantTitleId.value)
    proxy.$modal.msgSuccess('已授予')
    grantVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}
async function openHolders(row) { holderTitle.value = row; holders.value = (await listMemberTitle({ titleId: row.titleId })).data; holdersVisible.value = true }
function handleRevoke(row) { proxy.$modal.confirm(`收回「${row.memberNickname || '微信用户'}」的称号「${row.titleName}」？正在佩戴的会自动取消。`).then(() => revokeTitle(row.id)).then(() => { proxy.$modal.msgSuccess('已收回'); openHolders(holderTitle.value); getList() }).catch(() => {}) }
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; margin-left: 8px; }
.title { padding: 2px 10px; border: 1px solid; border-radius: 10px; font-size: 12px; }
</style>
