<template>
  <bounty-table ref="tableRef" tip="点击标题查看申请、进度、寄存、申诉和评价。违规悬赏可强制关闭，冻结积分退回发布人；申诉中的悬赏请到「申诉处理」仲裁。">
    <template #actions="{ row, reload }">
      <el-button link type="primary" @click="tableRef.openDetail(row)">详情</el-button>
      <el-button v-if="closable(row)" link type="danger" @click="handleClose(row, reload)" v-hasPermi="['craft:bounty:close']">强制关闭</el-button>
    </template>
  </bounty-table>
</template>

<script setup name="CraftBountyList">
import BountyTable from '../components/BountyTable.vue'
import { closeBounty } from '@/api/craft/bounty'

const { proxy } = getCurrentInstance()
const tableRef = ref()
function closable(row) { return ['REVIEWING', 'OPEN', 'MAKING', 'ACCEPTING'].includes(row.status) }
function handleClose(row, reload) {
  proxy.$prompt('强制关闭后冻结的奖励积分全部退回发布人，接单人不得积分。', `强制关闭「${row.title}」`, { inputPlaceholder: '请填写关闭原因', inputValidator: v => !!v?.trim() || '请填写关闭原因', type: 'warning', confirmButtonText: '确定关闭' })
    .then(({ value }) => closeBounty(row.bountyId, value.trim())).then(() => { proxy.$modal.msgSuccess('已关闭'); reload() }).catch(() => {})
}
</script>
