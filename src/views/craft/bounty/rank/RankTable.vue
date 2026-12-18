<template>
  <el-table v-loading="loading" :data="rows" empty-text="本周期还没有完成的悬赏">
    <el-table-column label="名次" width="80" align="center">
      <template #default="s"><span class="medal" :class="'r' + s.row.rankNo">{{ s.row.rankNo }}</span></template>
    </el-table-column>
    <el-table-column label="会员" min-width="160">
      <template #default="s">
        <div class="member">
          <el-avatar :size="32" :src="avatar(s.row.avatar)" icon="UserFilled" />
          <div>{{ s.row.nickname || '微信用户' }}<div class="sub">{{ s.row.memberNo }}</div></div>
        </div>
      </template>
    </el-table-column>
    <el-table-column label="称号" width="140"><template #default="s"><span v-if="s.row.titleName" class="title" :style="{ color: s.row.titleColor, borderColor: s.row.titleColor }">{{ s.row.titleName }}</span></template></el-table-column>
    <el-table-column :label="board === 'TAKER' ? '经验值（排序）' : '经验值'" prop="expValue" width="120" align="center" />
    <el-table-column :label="board === 'PUBLISHER' ? '完成数（排序）' : '完成数'" prop="doneCount" width="120" align="center" />
  </el-table>
</template>

<script setup>
defineProps({ rows: Array, loading: Boolean, board: String })
function avatar(path) { return !path ? '' : /^https?:/.test(path) ? path : import.meta.env.VITE_APP_BASE_API + path }
</script>

<style scoped>
.member { display: flex; align-items: center; gap: 10px; }
.sub { font-size: 12px; color: #909399; }
.medal { display: inline-block; width: 26px; height: 26px; line-height: 26px; border-radius: 50%; background: #f0f2f5; color: #606266; font-weight: 600; }
.medal.r1 { background: #f5c242; color: #fff; }
.medal.r2 { background: #b8c2cc; color: #fff; }
.medal.r3 { background: #d4915e; color: #fff; }
.title { padding: 1px 8px; border: 1px solid; border-radius: 10px; font-size: 12px; }
</style>
