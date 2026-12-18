<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="悬赏编号" prop="bountyNo"><el-input v-model="queryParams.bountyNo" clearable style="width:190px" @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="类型" prop="appealType">
        <el-select v-model="queryParams.appealType" placeholder="全部" clearable style="width:150px"><el-option v-for="(label, value) in APPEAL_TYPE" :key="value" :label="label" :value="value" /></el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部" clearable style="width:110px"><el-option label="处理中" value="OPEN" /><el-option label="已仲裁" value="RULED" /></el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button><el-button icon="Refresh" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><span class="list-tip">申诉中的悬赏不会自动确认。仲裁结果不可撤销；判定违约的一方扣信用分，低于阈值禁止发布和接单。</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="list">
      <el-table-column type="expand"><template #default="s"><div class="expand"><appeal-card :appeal="s.row" /></div></template></el-table-column>
      <el-table-column label="悬赏" min-width="200"><template #default="s"><el-link type="primary" @click="openDetail(s.row)">{{ s.row.bountyTitle }}</el-link><div class="sub">{{ s.row.bountyNo }} · 奖励 {{ s.row.reward }} 积分</div></template></el-table-column>
      <el-table-column label="发布人" width="120"><template #default="s">{{ s.row.publisherNickname || '微信用户' }}<div class="sub">{{ s.row.publisherNo }}</div></template></el-table-column>
      <el-table-column label="接单人" width="120"><template #default="s">{{ s.row.takerNickname || '微信用户' }}<div class="sub">{{ s.row.takerNo }}</div></template></el-table-column>
      <el-table-column label="发起" width="130"><template #default="s">{{ ROLE[s.row.initiatorRole] }} · {{ APPEAL_TYPE[s.row.appealType] }}</template></el-table-column>
      <el-table-column label="发起时间" prop="createTime" width="160" />
      <el-table-column label="状态" width="90" align="center"><template #default="s"><el-tag :type="s.row.status === 'OPEN' ? 'danger' : 'info'" size="small">{{ s.row.status === 'OPEN' ? '处理中' : RESULT[s.row.result] }}</el-tag></template></el-table-column>
      <el-table-column label="操作" width="90" align="center" fixed="right">
        <template #default="s"><el-button v-if="s.row.status === 'OPEN'" link type="primary" @click="openRuling(s.row)" v-hasPermi="['craft:bounty:arbitrate']">仲裁</el-button></template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="rulingVisible" :title="`仲裁 · ${current?.bountyTitle}`" width="620px" append-to-body>
      <appeal-card v-if="current" :appeal="current" />
      <el-form label-width="96px" class="ruling-form">
        <el-form-item label="仲裁结果" required>
          <el-radio-group v-model="form.result">
            <el-radio v-for="(label, value) in RESULT" :key="value" :value="value">{{ label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.result === 'SPLIT'" label="接单人所得" required>
          <el-input-number v-model="form.takerPoints" :min="1" :max="(current?.reward || 2) - 1" :precision="0" /> <span class="sub">积分（奖励 {{ current?.reward }}，其余退回发布人）</span>
        </el-form-item>
        <el-form-item v-if="form.result === 'EXTEND'" label="新截止时间" required>
          <el-date-picker v-model="form.newDeadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" :disabled-date="d => d.getTime() < Date.now() - 86400000" />
        </el-form-item>
        <el-form-item label="违约方">
          <el-radio-group v-model="form.faultParty"><el-radio value="NONE">无</el-radio><el-radio value="PUBLISHER">发布人</el-radio><el-radio value="TAKER">接单人</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="仲裁理由" required><el-input v-model="form.reason" type="textarea" :rows="3" maxlength="500" show-word-limit /></el-form-item>
        <div class="sub hint">{{ hint }}</div>
      </el-form>
      <template #footer><el-button @click="rulingVisible = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submit">确定仲裁</el-button></template>
    </el-dialog>

    <bounty-drawer v-model="drawerVisible" :bounty-id="drawerId" />
  </div>
</template>

<script setup name="CraftBountyAppeal">
import { listAppeal, arbitrate } from '@/api/craft/bounty'
import AppealCard from '../components/AppealCard.vue'
import BountyDrawer from '../components/BountyDrawer.vue'
import { APPEAL_TYPE, RESULT, ROLE } from '../components/meta'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const list = ref([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, bountyNo: undefined, appealType: undefined, status: 'OPEN' })
const rulingVisible = ref(false)
const submitting = ref(false)
const current = ref(null)
const form = reactive({ result: 'CONTINUE', takerPoints: 1, newDeadline: '', faultParty: 'NONE', reason: '' })
const drawerVisible = ref(false)
const drawerId = ref(null)
const hint = computed(() => ({
  CONTINUE: '悬赏回到申诉前的状态；待验收的重新开始计算自动确认时间。',
  EXTEND: '悬赏回到制作中，按新截止时间继续。',
  REFUND: '冻结积分全部退回发布人，悬赏取消。',
  PAY: '奖励积分全部结算给接单人（扣服务费），悬赏完成。',
  SPLIT: '按设置的积分结算给接单人（扣服务费），其余退回发布人，悬赏完成。'
}[form.result]))

function getList() { loading.value = true; listAppeal(queryParams).then(res => { list.value = res.rows; total.value = res.total }).finally(() => loading.value = false) }
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { proxy.resetForm('queryRef'); queryParams.status = 'OPEN'; handleQuery() }
function openDetail(row) { drawerId.value = row.bountyId; drawerVisible.value = true }
function openRuling(row) { current.value = row; Object.assign(form, { result: 'CONTINUE', takerPoints: Math.floor(row.reward / 2) || 1, newDeadline: '', faultParty: 'NONE', reason: '' }); rulingVisible.value = true }
async function submit() {
  if (!form.reason.trim()) return proxy.$modal.msgWarning('请填写仲裁理由')
  if (form.result === 'EXTEND' && !form.newDeadline) return proxy.$modal.msgWarning('请设置新截止时间')
  try { await proxy.$modal.confirm(`确定仲裁为「${RESULT[form.result]}」吗？仲裁结果不可撤销。`) } catch { return }
  submitting.value = true
  try {
    await arbitrate(current.value.appealId, {
      result: form.result, faultParty: form.faultParty, reason: form.reason.trim(),
      takerPoints: form.result === 'SPLIT' ? String(form.takerPoints) : '', newDeadline: form.result === 'EXTEND' ? form.newDeadline : ''
    })
    proxy.$modal.msgSuccess('已仲裁')
    rulingVisible.value = false
    getList()
  } finally {
    submitting.value = false
  }
}
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; }
.expand { padding: 4px 48px; }
.ruling-form { margin-top: 16px; }
.hint { padding-left: 96px; }
</style>
