<template>
  <div class="appeal">
    <div class="head">
      <el-tag :type="appeal.status === 'OPEN' ? 'danger' : 'info'" size="small">{{ appeal.status === 'OPEN' ? '处理中' : '已仲裁' }}</el-tag>
      <span>{{ ROLE[appeal.initiatorRole] }}发起 · {{ APPEAL_TYPE[appeal.appealType] }} · {{ appeal.createTime }}</span>
    </div>
    <div v-for="e in appeal.evidences" :key="e.evidenceId" class="evidence">
      <strong>{{ ROLE[e.role] }}：</strong>{{ e.content }} <span class="sub">{{ e.createTime }}</span>
      <div><image-preview v-for="img in imageList(e.images)" :key="img" :src="img" :width="56" :height="56" class="img" /></div>
    </div>
    <div v-if="appeal.status === 'RULED'" class="ruling">
      仲裁：{{ RESULT[appeal.result] }}<template v-if="appeal.result === 'SPLIT'">，接单人 {{ appeal.takerPoints }} 积分</template>
      <template v-if="appeal.newDeadline">，新截止时间 {{ appeal.newDeadline }}</template>
      <template v-if="appeal.faultParty && appeal.faultParty !== 'NONE'">，{{ ROLE[appeal.faultParty] }}违约</template>
      <div class="sub">{{ appeal.rulingBy }} {{ appeal.rulingTime }} · {{ appeal.rulingReason }}</div>
    </div>
  </div>
</template>

<script setup>
import { imageList, APPEAL_TYPE, RESULT, ROLE } from './meta'
defineProps({ appeal: { type: Object, required: true } })
</script>

<style scoped>
.appeal { padding: 10px 12px; margin-bottom: 10px; border: 1px solid var(--el-border-color-lighter); border-radius: 8px; }
.head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; color: #606266; }
.evidence { margin: 6px 0; line-height: 22px; }
.ruling { margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--el-border-color); }
.sub { color: #909399; font-size: 12px; }
.img { margin-right: 6px; }
</style>
