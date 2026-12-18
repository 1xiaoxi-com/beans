<template>
  <bounty-table ref="tableRef" fixed-status="REVIEWING" show-security :action-width="150"
    tip="含手机号、微信号、二维码、外部交易信息的悬赏请拒绝；图片需要人工查看。拒绝后冻结积分立即退回发布人。">
    <template #actions="{ row, reload }">
      <el-button link type="primary" @click="tableRef.openDetail(row)">查看</el-button>
      <el-button link type="success" @click="handleApprove(row, reload)" v-hasPermi="['craft:bounty:review']">通过</el-button>
      <el-button link type="danger" @click="handleReject(row, reload)" v-hasPermi="['craft:bounty:review']">拒绝</el-button>
    </template>
  </bounty-table>
</template>

<script setup name="CraftBountyReview">
import BountyTable from '../components/BountyTable.vue'
import { approveBounty, rejectBounty } from '@/api/craft/bounty'

const { proxy } = getCurrentInstance()
const tableRef = ref()
function handleApprove(row, reload) {
  proxy.$modal.confirm(`确定通过「${row.title}」吗？通过后在悬赏大厅展示。请确认参考图不含联系方式或二维码。`).then(() => approveBounty(row.bountyId)).then(() => { proxy.$modal.msgSuccess('已通过'); reload() }).catch(() => {})
}
function handleReject(row, reload) {
  proxy.$prompt('拒绝后冻结的奖励积分立即退回发布人。', `拒绝「${row.title}」`, { inputPlaceholder: '请填写拒绝原因，会展示给发布人', inputValidator: v => !!v?.trim() || '请填写拒绝原因', type: 'warning' })
    .then(({ value }) => rejectBounty(row.bountyId, value.trim())).then(() => { proxy.$modal.msgSuccess('已拒绝'); reload() }).catch(() => {})
}
</script>
