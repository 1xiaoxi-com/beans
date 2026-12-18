<template>
  <div class="app-container">
    <el-alert type="info" :closable="false" show-icon class="mb16"
      title="先扫顾客的会员码，再选择要登记的悬赏。接单人送成品：成品寄存（拍照）；发布人到店验收：验收交付或验收不通过；发布人提供材料：材料寄存，接单人领取材料。" />
    <el-card shadow="never" class="mb16">
      <div class="who">
        <member-picker v-model="member" style="flex:1" />
      </div>
    </el-card>

    <el-table v-if="member" v-loading="loading" :data="rows" empty-text="该会员没有需要登记的悬赏">
      <el-table-column label="悬赏" min-width="200">
        <template #default="s"><el-link type="primary" @click="openDetail(s.row)">{{ s.row.title }}</el-link><div class="sub">{{ s.row.bountyNo }} · 奖励 {{ s.row.reward }} 积分</div></template>
      </el-table-column>
      <el-table-column label="该会员身份" width="100" align="center"><template #default="s">{{ s.row.publisherId === member.memberId ? '发布人' : '接单人' }}</template></el-table-column>
      <el-table-column label="状态" width="90" align="center"><template #default="s"><el-tag :type="statusMeta(s.row.status).type" size="small">{{ statusMeta(s.row.status).label }}</el-tag></template></el-table-column>
      <el-table-column label="材料" width="140"><template #default="s"><template v-if="s.row.materialMode === 'PUBLISHER'">{{ s.row.materialPicked ? '已领取' : s.row.materialDeposited ? '已寄存待领取' : '待发布人寄存' }}</template><span v-else class="sub">接单人自备</span></template></el-table-column>
      <el-table-column label="截止时间" prop="deadline" width="160" />
      <el-table-column label="可登记" min-width="260">
        <template #default="s">
          <el-button v-for="a in actions(s.row)" :key="a.kind" size="small" :type="a.type" @click="openForm(s.row, a)" v-hasPermi="['craft:bounty:deposit']">{{ a.label }}</el-button>
          <span v-if="!actions(s.row).length" class="sub">当前无需登记</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="formVisible" :title="`${action?.label} · ${current?.title}`" width="520px" append-to-body>
      <el-form label-width="80px">
        <el-form-item v-if="action?.kind === 'REJECT'" label="不通过原因" required><el-input v-model="form.reason" type="textarea" :rows="3" maxlength="200" placeholder="如：尺寸与要求不符" /></el-form-item>
        <template v-else>
          <el-form-item :label="action?.kind === 'PRODUCT_IN' ? '成品照片' : '照片'" :required="action?.kind === 'PRODUCT_IN'"><image-upload v-model="form.images" :limit="6" /></el-form-item>
          <el-form-item label="备注"><el-input v-model="form.remark" maxlength="200" /></el-form-item>
        </template>
        <el-alert v-if="action?.kind === 'PRODUCT_OUT'" type="success" :closable="false" title="确认发布人当面验收通过后提交，系统立即把奖励积分结算给接单人。" />
        <el-alert v-if="action?.kind === 'REJECT'" type="warning" :closable="false" title="提交后悬赏进入申诉中，请到「申诉处理」听取双方陈述后仲裁。" />
      </el-form>
      <template #footer><el-button @click="formVisible = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submit">确定</el-button></template>
    </el-dialog>

    <bounty-drawer v-model="drawerVisible" :bounty-id="drawerId" />
  </div>
</template>

<script setup name="CraftBountyDeposit">
import MemberPicker from '@/views/craft/table/components/MemberPicker.vue'
import BountyDrawer from '../components/BountyDrawer.vue'
import { listBounty, getBounty, depositBounty, rejectOnSite } from '@/api/craft/bounty'
import { statusMeta } from '../components/meta'

const { proxy } = getCurrentInstance()
const member = ref(null)
const loading = ref(false)
const rows = ref([])
const formVisible = ref(false)
const submitting = ref(false)
const current = ref(null)
const action = ref(null)
const form = reactive({ images: '', remark: '', reason: '' })
const drawerVisible = ref(false)
const drawerId = ref(null)

/** 按会员身份和悬赏状态给出可登记的操作，与后端校验一致 */
function actions(row) {
  const id = member.value?.memberId
  const list = []
  if (row.publisherId === id) {
    if (row.materialMode === 'PUBLISHER' && !row.materialDeposited && ['OPEN', 'MAKING'].includes(row.status)) list.push({ kind: 'MATERIAL_IN', label: '材料寄存', type: 'primary' })
    if (row.status === 'ACCEPTING') {
      list.push({ kind: 'PRODUCT_OUT', label: '验收通过并交付', type: 'success' })
      list.push({ kind: 'REJECT', label: '验收不通过', type: 'danger' })
    }
  }
  if (row.takerId === id && row.status === 'MAKING') {
    if (row.materialMode === 'PUBLISHER' && row.materialDeposited && !row.materialPicked) list.push({ kind: 'MATERIAL_OUT', label: '领取材料', type: 'primary' })
    list.push({ kind: 'PRODUCT_IN', label: '成品寄存', type: 'warning' })
  }
  return list
}

/** 该会员作为发布人或接单人、进行中的悬赏；列表接口不返回材料状态，逐个补详情 */
async function load() {
  if (!member.value) { rows.value = []; return }
  loading.value = true
  try {
    const res = await listBounty({ pageNum: 1, pageSize: 50, 'params[memberNo]': member.value.memberNo, 'params[statuses]': 'OPEN,MAKING,ACCEPTING' })
    const details = await Promise.all(res.rows.map(r => getBounty(r.bountyId).then(d => ({ ...r, ...d.data.bounty }))))
    rows.value = details
  } finally {
    loading.value = false
  }
}
watch(member, load)

function openForm(row, a) { current.value = row; action.value = a; Object.assign(form, { images: '', remark: '', reason: '' }); formVisible.value = true }
function openDetail(row) { drawerId.value = row.bountyId; drawerVisible.value = true }
async function submit() {
  const kind = action.value.kind
  if (kind === 'PRODUCT_IN' && !form.images) return proxy.$modal.msgWarning('请拍照登记成品')
  if (kind === 'REJECT' && !form.reason.trim()) return proxy.$modal.msgWarning('请填写不通过原因')
  submitting.value = true
  try {
    if (kind === 'REJECT') await rejectOnSite(current.value.bountyId, { memberId: String(member.value.memberId), reason: form.reason.trim() })
    else await depositBounty(current.value.bountyId, { kind, memberId: String(member.value.memberId), images: form.images || '', remark: form.remark.trim() })
    proxy.$modal.msgSuccess('已登记')
    formVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.mb16 { margin-bottom: 16px; }
.who { display: flex; gap: 12px; align-items: center; max-width: 520px; }
.sub { font-size: 12px; color: #909399; }
</style>
