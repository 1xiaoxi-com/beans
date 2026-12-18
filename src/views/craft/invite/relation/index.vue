<template>
  <el-tabs v-model="tab" class="relation-tabs">
    <el-tab-pane label="邀请关系" name="detail"><relation-table /></el-tab-pane>
    <!-- 按邀请人汇总邀请人数和到店转化率（PRD 8.5），点到这个页签时才加载 -->
    <el-tab-pane label="按邀请人汇总" name="summary" lazy><inviter-summary /></el-tab-pane>
  </el-tabs>
</template>

<script setup name="CraftInviteRelation">
import RelationTable from '../components/RelationTable.vue'
import InviterSummary from '../components/InviterSummary.vue'

const tab = ref('detail')
</script>

<style scoped>
.relation-tabs { padding: 10px 20px 0; }
.relation-tabs :deep(.app-container) { padding: 10px 0 20px; }
</style>
