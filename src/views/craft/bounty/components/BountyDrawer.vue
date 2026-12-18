<template>
  <el-drawer :model-value="modelValue" :title="bounty ? `${bounty.title}（${bounty.bountyNo}）` : '悬赏详情'" size="680px" append-to-body @update:model-value="emit('update:modelValue', $event)">
    <div v-loading="loading">
      <template v-if="bounty">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="状态"><el-tag :type="statusMeta(bounty.status).type" size="small">{{ statusMeta(bounty.status).label }}</el-tag></el-descriptions-item>
          <el-descriptions-item label="奖励积分"><strong>{{ bounty.reward }}</strong><span v-if="Number(bounty.serviceRate)" class="sub"> · 服务费 {{ Number(bounty.serviceRate) }}%</span></el-descriptions-item>
          <el-descriptions-item label="发布人">{{ bounty.publisherNickname || '微信用户' }}（{{ bounty.publisherNo }}）</el-descriptions-item>
          <el-descriptions-item label="接单人">{{ bounty.takerId ? `${bounty.takerNickname || '微信用户'}（${bounty.takerNo}）` : '—' }}</el-descriptions-item>
          <el-descriptions-item label="难度 / 规格">{{ DIFFICULTY[bounty.difficulty] }} · {{ bounty.beadSize }} · {{ bounty.productForm }}{{ bounty.finishedSize ? ' · ' + bounty.finishedSize : '' }}</el-descriptions-item>
          <el-descriptions-item label="截止时间">{{ bounty.deadline }}<span v-if="bounty.extendDeadline" class="sub"> · 申请延期至 {{ bounty.extendDeadline }}</span></el-descriptions-item>
          <el-descriptions-item label="接单 / 材料">{{ TAKE_MODE[bounty.takeMode] }} · {{ MATERIAL[bounty.materialMode] }}<span v-if="bounty.materialMode === 'PUBLISHER'" class="sub">（{{ bounty.materialPicked ? '已领取' : bounty.materialDeposited ? '已寄存待领取' : '未寄存' }}）</span></el-descriptions-item>
          <el-descriptions-item label="发布时间">{{ bounty.createTime }}</el-descriptions-item>
          <el-descriptions-item label="制作要求" :span="2"><div class="pre">{{ bounty.requirement }}</div></el-descriptions-item>
          <el-descriptions-item label="参考图" :span="2"><image-preview v-for="img in imageList(bounty.images)" :key="img" :src="img" :width="72" :height="72" class="img" /></el-descriptions-item>
          <el-descriptions-item label="内容检测" :span="2"><span :class="{ danger: (bounty.securityResult || '').startsWith('风险') }">{{ bounty.securityResult || '—' }}</span></el-descriptions-item>
          <el-descriptions-item v-if="bounty.reviewBy" label="审核" :span="2">{{ bounty.reviewBy }} {{ bounty.reviewTime }}<span v-if="bounty.rejectReason"> · 拒绝：{{ bounty.rejectReason }}</span></el-descriptions-item>
          <el-descriptions-item v-if="bounty.finishTime" label="结果" :span="2">
            {{ bounty.finishTime }} ·
            <template v-if="bounty.status === 'DONE'">接单人得 {{ bounty.takerPoints }} 积分<span v-if="bounty.feePoints">（服务费 {{ bounty.feePoints }}）</span><span v-if="bounty.refundPoints">，退回发布人 {{ bounty.refundPoints }}</span>（{{ { ACCEPT: '验收通过', AUTO: '超时自动确认', RULING: '仲裁' }[bounty.finishType] }}）</template>
            <template v-else>{{ bounty.closeReason }}，退回 {{ bounty.refundPoints }} 积分</template>
          </el-descriptions-item>
        </el-descriptions>

        <h4>接单申请</h4>
        <el-table :data="detail.applies" size="small" empty-text="暂无申请">
          <el-table-column label="申请人" min-width="120"><template #default="s">{{ s.row.memberNickname || '微信用户' }}<div class="sub">{{ s.row.memberNo }}</div></template></el-table-column>
          <el-table-column label="称号" prop="memberTitle" width="100" />
          <el-table-column label="信用分" prop="creditScore" width="70" align="center" />
          <el-table-column label="已完成" prop="doneCount" width="70" align="center" />
          <el-table-column label="说明" prop="note" min-width="140" show-overflow-tooltip />
          <el-table-column label="状态" width="80" align="center"><template #default="s">{{ { APPLIED: '已申请', SELECTED: '已选中', UNSELECTED: '未选中', WITHDRAWN: '已撤回', ABANDONED: '已放弃' }[s.row.status] }}</template></el-table-column>
        </el-table>

        <h4>制作进度</h4>
        <el-timeline v-if="detail.progress && detail.progress.length">
          <el-timeline-item v-for="p in detail.progress" :key="p.progressId" :timestamp="p.createTime">
            完成 {{ p.percent }}%<span v-if="p.note"> · {{ p.note }}</span>
            <div><image-preview v-for="img in imageList(p.images)" :key="img" :src="img" :width="56" :height="56" class="img" /></div>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="sub">暂无进度</div>

        <h4>双方站内留言</h4>
        <el-timeline v-if="detail.comments && detail.comments.length">
          <el-timeline-item v-for="c in detail.comments" :key="c.commentId" :timestamp="c.createTime">
            <strong>{{ ROLE[c.role] || c.role }}（{{ c.memberNickname || '微信用户' }}）</strong>：{{ c.content }}
            <div v-if="c.images"><image-preview v-for="img in imageList(c.images)" :key="img" :src="img" :width="56" :height="56" class="img" /></div>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="sub">暂无留言</div>

        <h4>寄存记录</h4>
        <el-table :data="detail.deposits" size="small" empty-text="暂无寄存记录">
          <el-table-column label="时间" prop="createTime" width="160" />
          <el-table-column label="类型" width="90"><template #default="s">{{ DEPOSIT_KIND[s.row.kind] }}</template></el-table-column>
          <el-table-column label="会员" width="110"><template #default="s">{{ s.row.memberNickname || '微信用户' }}</template></el-table-column>
          <el-table-column label="照片 / 备注" min-width="160"><template #default="s"><image-preview v-for="img in imageList(s.row.images)" :key="img" :src="img" :width="40" :height="40" class="img" />{{ s.row.remark }}</template></el-table-column>
          <el-table-column label="登记人" prop="operator" width="80" />
        </el-table>

        <template v-if="detail.appeals && detail.appeals.length">
          <h4>申诉</h4>
          <appeal-card v-for="a in detail.appeals" :key="a.appealId" :appeal="a" />
        </template>

        <template v-if="detail.reviews && detail.reviews.length">
          <h4>互评</h4>
          <div v-for="r in detail.reviews" :key="r.reviewId" class="review">{{ ROLE[r.reviewerRole] }}评价：<el-rate :model-value="r.stars" disabled size="small" /> {{ r.tags }}</div>
        </template>
      </template>
    </div>
  </el-drawer>
</template>

<script setup>
import { getBounty } from '@/api/craft/bounty'
import AppealCard from './AppealCard.vue'
import { statusMeta, imageList, DIFFICULTY, MATERIAL, TAKE_MODE, DEPOSIT_KIND, ROLE } from './meta'

const props = defineProps({ modelValue: Boolean, bountyId: Number })
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const detail = ref({})
const bounty = computed(() => detail.value.bounty)

async function load() {
  if (!props.bountyId) return
  loading.value = true
  try { detail.value = (await getBounty(props.bountyId)).data } finally { loading.value = false }
}
watch(() => [props.modelValue, props.bountyId], ([visible]) => { if (visible) { detail.value = {}; load() } })
defineExpose({ reload: load })
</script>

<style scoped>
h4 { margin: 20px 0 8px; }
.sub { color: #909399; font-size: 12px; }
.danger { color: #f56c6c; }
.pre { white-space: pre-wrap; }
.img { margin-right: 6px; }
.review { margin-bottom: 6px; display: flex; align-items: center; gap: 6px; }
</style>
