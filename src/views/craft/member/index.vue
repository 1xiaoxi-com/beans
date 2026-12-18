<template>
  <div class="app-container">
    <el-form ref="queryRef" v-show="showSearch" :model="queryParams" :inline="true">
      <el-form-item label="会员号" prop="memberNo">
        <el-input v-model="queryParams.memberNo" placeholder="如 D0000001" clearable style="width:140px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="注册来源" prop="registerSource">
        <el-select v-model="queryParams.registerSource" placeholder="全部来源" clearable style="width:130px">
          <el-option v-for="s in SOURCES" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="邀请人会员号" prop="inviterNo">
        <el-input v-model="queryParams.inviterNo" placeholder="如 D0000001" clearable style="width:140px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="queryParams.nickname" placeholder="请输入昵称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="queryParams.phone" placeholder="请输入手机号" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width:120px"><el-option label="正常" value="0" /><el-option label="停用" value="1" /></el-select>
      </el-form-item>
      <el-form-item label="注册时间">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Search" @click="lookupVisible = true" v-hasPermi="['craft:member:lookup']">识别会员</el-button></el-col>
      <el-col :span="1.5"><el-button plain icon="Picture" @click="storeQrVisible = true">门店二维码</el-button></el-col>
      <el-col :span="1.5"><span class="list-tip">识别会员支持扫会员码（60 秒有效、只能用一次）、会员号或手机号</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="members">
      <el-table-column label="会员号" prop="memberNo" width="120" align="center">
        <template #default="scope">{{ scope.row.memberNo || '—' }}</template>
      </el-table-column>
      <el-table-column label="头像" width="80" align="center">
        <template #default="scope">
          <image-preview v-if="scope.row.avatar" :src="scope.row.avatar" :width="36" :height="36" />
          <el-avatar v-else :size="36" icon="UserFilled" />
        </template>
      </el-table-column>
      <el-table-column label="昵称" prop="nickname" min-width="140"><template #default="scope">{{ scope.row.nickname || '微信用户' }}</template></el-table-column>
      <el-table-column label="手机号" prop="phone" width="140"><template #default="scope">{{ scope.row.phone || '未绑定' }}</template></el-table-column>
      <el-table-column label="状态" width="100" align="center">
        <template #default="scope">
          <el-switch v-model="scope.row.status" active-value="0" inactive-value="1" :disabled="!canEdit" @change="handleStatusChange(scope.row)" />
        </template>
      </el-table-column>
      <el-table-column label="注册来源" width="110" align="center"><template #default="scope">{{ sourceLabel(scope.row.registerSource) }}</template></el-table-column>
      <el-table-column label="邀请人" min-width="120">
        <template #default="scope"><template v-if="scope.row.inviterNo">{{ scope.row.inviterNickname || '微信用户' }}<div class="sub">{{ scope.row.inviterNo }}</div></template><span v-else class="sub">—</span></template>
      </el-table-column>
      <el-table-column label="余额" width="100" align="right"><template #default="scope">¥{{ Number(scope.row.balance || 0).toFixed(2) }}</template></el-table-column>
      <el-table-column label="积分" prop="points" width="80" align="center" />
      <el-table-column label="佩戴称号" width="110" align="center"><template #default="scope">{{ scope.row.titleName || '—' }}</template></el-table-column>
      <el-table-column label="累计消费" width="120" align="right"><template #default="scope">¥{{ money(scope.row.totalConsume) }}<div class="sub">{{ scope.row.settleCount || 0 }} 次到店</div></template></el-table-column>
      <el-table-column label="注册时间" prop="createTime" width="170" />
      <el-table-column label="最后登录" prop="lastLoginTime" width="170" />
      <el-table-column label="登录IP" prop="lastLoginIp" width="140" />
      <el-table-column label="操作" width="130" align="center" fixed="right">
        <template #default="scope">
          <el-button link type="primary" @click="showDetail(scope.row)">详情</el-button>
          <el-button link type="warning" @click="showAdjust(scope.row)" v-hasPermi="['craft:member:adjust']">调整</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="lookupVisible" title="识别会员" width="440px" append-to-body>
      <member-picker v-model="lookedUp" style="width:100%" />
      <div v-if="lookedUp" class="lookup-result">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="会员号">{{ lookedUp.memberNo }}</el-descriptions-item>
          <el-descriptions-item label="昵称">{{ lookedUp.nickname || '微信用户' }}</el-descriptions-item>
          <el-descriptions-item label="可用余额">¥{{ Number(lookedUp.balance || 0).toFixed(2) }}</el-descriptions-item>
          <el-descriptions-item label="可用积分">{{ lookedUp.points }}</el-descriptions-item>
        </el-descriptions>
        <div class="form-tip">开台、结算时也可以直接在这个框里扫会员码识别。</div>
      </div>
    </el-dialog>

    <!-- 门店物料二维码（PRD 6.1、7.1）：扫码注册的会员，注册来源记为「门店物料」，场景值是物料编号 -->
    <el-dialog v-model="storeQrVisible" title="门店二维码" width="440px" append-to-body>
      <p class="list-tip" style="line-height:20px">贴在桌面、前台立牌上的小程序码。顾客扫码注册后，注册来源记为「门店物料」，场景值就是下面填的物料编号。同一个编号只生成一次；小程序发布线上版本后才能生成。</p>
      <div style="display:flex;gap:8px;margin:12px 0">
        <el-input v-model="storeQrName" placeholder="物料编号，如 A01、front-desk" maxlength="26" clearable @keyup.enter="makeStoreQr" />
        <el-button type="primary" :loading="storeQrLoading" @click="makeStoreQr">生成</el-button>
      </div>
      <div v-if="storeQr" style="text-align:center">
        <el-image :src="storeQr.src" fit="contain" style="width:220px;height:220px" />
        <div><el-link type="primary" :href="storeQr.src" :download="`store-${storeQr.name}.png`" target="_blank">下载 store-{{ storeQr.name }}.png</el-link></div>
      </div>
    </el-dialog>

    <el-dialog v-model="detailVisible" :title="`会员详情 · ${currentMember?.nickname || '微信用户'}（${currentMember?.memberNo || ''}）`" width="960px" append-to-body>
      <el-descriptions v-if="assets" :column="3" border size="small" class="mb16">
        <el-descriptions-item label="可用余额"><strong>¥{{ money(assets.balance) }}</strong></el-descriptions-item>
        <el-descriptions-item label="可用积分"><strong>{{ assets.points }}</strong></el-descriptions-item>
        <el-descriptions-item label="冻结积分">{{ assets.frozenPoints }}</el-descriptions-item>
        <el-descriptions-item label="本金（可提现）">¥{{ money(assets.principal) }}</el-descriptions-item>
        <el-descriptions-item label="赠送金">¥{{ money(assets.gift) }}</el-descriptions-item>
        <el-descriptions-item label="返利金"><span :class="{ minus: Number(assets.rebate) < 0 }">¥{{ money(assets.rebate) }}</span></el-descriptions-item>
        <el-descriptions-item label="提现冻结">¥{{ money(assets.withdrawFrozen) }}</el-descriptions-item>
        <el-descriptions-item label="已用赠送金">¥{{ money(assets.giftUsed) }}</el-descriptions-item>
        <el-descriptions-item label="可提现">¥{{ money(assets.withdrawable) }}</el-descriptions-item>
      </el-descriptions>
      <el-tabs v-model="logTab" @tab-change="logQuery.pageNum = 1; loadLogs()">
        <el-tab-pane label="余额流水" name="balance" />
        <el-tab-pane label="积分流水" name="points" />
        <el-tab-pane label="消费记录" name="settle" />
        <el-tab-pane label="邀请关系" name="invite" />
        <el-tab-pane label="悬赏" name="bounty" />
        <el-tab-pane label="称号" name="title" />
      </el-tabs>

      <el-table v-if="logTab === 'settle'" v-loading="logLoading" :data="logs" size="small" empty-text="还没有到店消费">
        <el-table-column label="结算时间" prop="createTime" width="160" />
        <el-table-column label="消费单号" prop="settleNo" width="180" />
        <el-table-column label="台位" prop="seatName" width="80" />
        <el-table-column label="时长" width="80" align="right"><template #default="scope">{{ scope.row.actualMinutes }} 分钟</template></el-table-column>
        <el-table-column label="套餐" min-width="140" show-overflow-tooltip><template #default="scope">{{ (scope.row.items || []).map(i => i.packageName).join('、') || scope.row.matchedPackageName || '—' }}</template></el-table-column>
        <el-table-column label="渠道" width="80" align="center"><template #default="scope">{{ CHANNEL[scope.row.payChannel] || scope.row.payChannel }}</template></el-table-column>
        <el-table-column label="扣款" width="90" align="right"><template #default="scope">{{ Number(scope.row.deductAmount) ? '¥' + money(scope.row.deductAmount) : '—' }}</template></el-table-column>
        <el-table-column label="积分" prop="points" width="70" align="right" />
        <el-table-column label="状态" width="80" align="center"><template #default="scope"><el-tag size="small" :type="scope.row.status === 'DONE' ? 'success' : 'info'">{{ scope.row.status === 'DONE' ? '已完成' : '已撤销' }}</el-tag></template></el-table-column>
      </el-table>

      <template v-else-if="logTab === 'invite'">
        <el-descriptions :column="2" border size="small" class="mb16">
          <el-descriptions-item label="邀请人">{{ currentMember?.inviterNo ? `${currentMember.inviterNickname || '微信用户'}（${currentMember.inviterNo}）` : '无' }}</el-descriptions-item>
          <el-descriptions-item label="注册来源">{{ sourceLabel(currentMember?.registerSource) }}</el-descriptions-item>
        </el-descriptions>
        <el-table v-loading="logLoading" :data="logs" size="small" empty-text="还没有邀请过好友">
          <el-table-column label="被邀请人" min-width="140"><template #default="scope">{{ scope.row.inviteeNickname || '微信用户' }}<div class="sub">{{ scope.row.inviteeNo }}</div></template></el-table-column>
          <el-table-column label="绑定时间" prop="bindTime" width="160" />
          <el-table-column label="首次到店" width="160"><template #default="scope">{{ scope.row.firstSettleTime || '未到店' }}</template></el-table-column>
          <el-table-column label="返利次数" prop="rebateTimes" width="90" align="center" />
          <el-table-column label="累计返利" width="100" align="right"><template #default="scope">¥{{ money(scope.row.rebateTotal) }}</template></el-table-column>
        </el-table>
      </template>

      <el-table v-else-if="logTab === 'bounty'" v-loading="logLoading" :data="logs" size="small" empty-text="没有发布或接取过悬赏">
        <el-table-column label="悬赏" min-width="180" show-overflow-tooltip><template #default="scope">{{ scope.row.title }}<div class="sub">{{ scope.row.bountyNo }}</div></template></el-table-column>
        <el-table-column label="身份" width="80" align="center"><template #default="scope">{{ scope.row.publisherId === currentMember?.memberId ? '发布人' : '接单人' }}</template></el-table-column>
        <el-table-column label="奖励积分" prop="reward" width="90" align="right" />
        <el-table-column label="状态" width="90" align="center"><template #default="scope"><el-tag size="small" :type="bountyMeta(scope.row.status).type">{{ bountyMeta(scope.row.status).label }}</el-tag></template></el-table-column>
        <el-table-column label="发布时间" prop="createTime" width="160" />
      </el-table>

      <el-table v-else-if="logTab === 'title'" v-loading="logLoading" :data="logs" size="small" empty-text="还没有称号">
        <el-table-column label="称号" min-width="140"><template #default="scope"><span :style="{ color: scope.row.color }">{{ scope.row.titleName }}</span></template></el-table-column>
        <el-table-column label="类型" width="90" align="center"><template #default="scope">{{ TITLE_TYPE[scope.row.type] || scope.row.type }}</template></el-table-column>
        <el-table-column label="获得时间" prop="grantTime" width="160" />
        <el-table-column label="有效期至" width="160"><template #default="scope">{{ scope.row.expireTime || '永久' }}</template></el-table-column>
        <el-table-column label="状态" width="90" align="center"><template #default="scope">{{ scope.row.revoked ? '已收回' : scope.row.worn ? '佩戴中' : '已获得' }}</template></el-table-column>
      </el-table>

      <el-table v-else v-loading="logLoading" :data="logs" size="small">
        <el-table-column label="时间" prop="createTime" width="160" />
        <el-table-column label="类型" prop="title" min-width="170" show-overflow-tooltip />
        <template v-if="logTab === 'balance'">
          <el-table-column label="本金" width="85" align="right"><template #default="scope"><span :class="cls(scope.row.changePrincipal)">{{ signed(scope.row.changePrincipal, true) }}</span></template></el-table-column>
          <el-table-column label="赠送金" width="85" align="right"><template #default="scope"><span :class="cls(scope.row.changeGift)">{{ signed(scope.row.changeGift, true) }}</span></template></el-table-column>
          <el-table-column label="返利金" width="85" align="right"><template #default="scope"><span :class="cls(scope.row.changeRebate)">{{ signed(scope.row.changeRebate, true) }}</span></template></el-table-column>
        </template>
        <template v-else>
          <el-table-column label="变动" width="90" align="right"><template #default="scope"><span :class="cls(scope.row.changeAvailable)">{{ signed(scope.row.changeAvailable) }}</span></template></el-table-column>
          <el-table-column label="变动后" prop="availableAfter" width="90" align="right" />
        </template>
        <el-table-column label="操作人" prop="operator" width="80" align="center" />
        <el-table-column label="备注" prop="remark" min-width="120" show-overflow-tooltip />
      </el-table>
      <pagination v-show="logTotal > 0 && logTab !== 'title'" v-model:page="logQuery.pageNum" v-model:limit="logQuery.pageSize" :total="logTotal" @pagination="loadLogs" />
    </el-dialog>

    <el-dialog v-model="adjustVisible" :title="`手工调整 · ${currentMember?.nickname || '微信用户'}（${currentMember?.memberNo || ''}）`" width="480px" append-to-body>
      <el-form ref="adjustRef" :model="adjustForm" :rules="adjustRules" label-width="90px">
        <el-form-item label="调整项目" prop="target">
          <el-radio-group v-model="adjustForm.target">
            <el-radio-button value="PRINCIPAL">本金</el-radio-button>
            <el-radio-button value="GIFT">赠送金</el-radio-button>
            <el-radio-button value="REBATE">返利金</el-radio-button>
            <el-radio-button value="POINTS">积分</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="assets" label="当前">
          <span>{{ adjustForm.target === 'POINTS' ? assets.points + ' 积分' : '¥' + money(assets[{ PRINCIPAL: 'principal', GIFT: 'gift', REBATE: 'rebate' }[adjustForm.target]]) }}</span>
        </el-form-item>
        <el-form-item label="调整数量" prop="amount">
          <el-input-number v-model="adjustForm.amount" :precision="adjustForm.target === 'POINTS' ? 0 : 2" :step="adjustForm.target === 'POINTS' ? 10 : 1" style="width:200px" />
          <div class="form-tip">正数增加，负数扣减。门店原有的线下储值会员，按实际余额录入本金和赠送金。</div>
        </el-form-item>
        <el-form-item label="调整原因" prop="reason"><el-input v-model="adjustForm.reason" type="textarea" :rows="2" maxlength="200" show-word-limit /></el-form-item>
      </el-form>
      <template #footer><el-button @click="adjustVisible = false">取消</el-button><el-button type="primary" :loading="adjusting" @click="submitAdjust">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftMember">
import { listMember, changeMemberStatus, listMemberPoints, listMemberBalance, getMemberAssets, adjustMember, getStoreQrcode } from '@/api/craft/member'
import { listSettle } from '@/api/craft/settle'
import { listInvite } from '@/api/craft/invite'
import { listBounty, listMemberTitle } from '@/api/craft/bounty'
import { statusMeta as bountyMeta } from '@/views/craft/bounty/components/meta'
import MemberPicker from '@/views/craft/table/components/MemberPicker.vue'
import { checkPermi } from '@/utils/permission'

const { proxy } = getCurrentInstance()
const loading = ref(false)
const showSearch = ref(true)
const total = ref(0)
const members = ref([])
const dateRange = ref([])
const canEdit = checkPermi(['craft:member:edit'])
const queryParams = reactive({ pageNum: 1, pageSize: 10, memberNo: undefined, registerSource: undefined, inviterNo: undefined, nickname: undefined, phone: undefined, status: undefined })
const SOURCES = [
  { value: 'INVITE', label: '邀请二维码' },
  { value: 'STORE_QR', label: '门店物料' },
  { value: 'SHARE', label: '分享卡片' },
  { value: 'DIRECT', label: '直接进入' }
]
const lookupVisible = ref(false)
const lookedUp = ref(null)
const storeQrVisible = ref(false)
const storeQrName = ref('')
const storeQrLoading = ref(false)
const storeQr = ref(null)

/** 门店物料二维码：编号只能用字母、数字、下划线、短横线（小程序码的场景值不支持中文） */
async function makeStoreQr() {
  const name = storeQrName.value.trim()
  if (!/^[A-Za-z0-9_-]{1,26}$/.test(name)) return proxy.$modal.msgWarning('物料编号只能用字母、数字、下划线和短横线，最多 26 个字符')
  storeQrLoading.value = true
  try {
    const res = await getStoreQrcode(name)
    storeQr.value = { name: res.data.name, src: import.meta.env.VITE_APP_BASE_API + res.data.url }
  } finally {
    storeQrLoading.value = false
  }
}
const currentMember = ref(null)
const assets = ref(null)
const detailVisible = ref(false)
const logTab = ref('balance')
const logLoading = ref(false)
const logs = ref([])
const logTotal = ref(0)
const logQuery = reactive({ pageNum: 1, pageSize: 10, memberId: undefined })
const adjustVisible = ref(false)
const adjusting = ref(false)
const adjustForm = reactive({ target: 'PRINCIPAL', amount: undefined, reason: '' })
const adjustRules = {
  amount: [{ required: true, message: '请输入调整数量', trigger: 'blur' }, { validator: (r, v, cb) => (Number(v) ? cb() : cb(new Error('调整数量不能为 0'))), trigger: 'blur' }],
  reason: [{ required: true, message: '请填写调整原因', trigger: 'blur' }]
}

const CHANNEL = { STORED: '储值', MEITUAN: '美团', DOUYIN: '抖音', ONSITE: '现场' }
const TITLE_TYPE = { LEVEL: '等级', HONOR: '荣誉', ASSIGNED: '指定' }
function sourceLabel(value) { return SOURCES.find(s => s.value === value)?.label || value || '—' }
function money(value) { return Number(value || 0).toFixed(2) }
function signed(value, isMoney) { const n = Number(value || 0); return n ? (n > 0 ? '+' : '') + (isMoney ? n.toFixed(2) : n) : '—' }
function cls(value) { const n = Number(value || 0); return n > 0 ? 'plus' : n < 0 ? 'minus' : 'sub' }
async function loadAssets(row) { assets.value = (await getMemberAssets(row.memberId)).data }
function showDetail(row) {
  currentMember.value = row
  assets.value = null
  logTab.value = 'balance'
  logQuery.pageNum = 1
  logQuery.memberId = row.memberId
  detailVisible.value = true
  loadAssets(row)
  loadLogs()
}
/** 详情页签：流水按会员 ID 查；消费、邀请、悬赏按会员号查；称号一次返回全部 */
function loadLogs() {
  logLoading.value = true
  logs.value = []
  const m = currentMember.value
  const page = { pageNum: logQuery.pageNum, pageSize: logQuery.pageSize }
  let req
  if (logTab.value === 'settle') req = listSettle({ ...page, memberNo: m.memberNo })
  else if (logTab.value === 'invite') req = listInvite({ ...page, inviterNo: m.memberNo })
  else if (logTab.value === 'bounty') req = listBounty({ ...page, 'params[memberNo]': m.memberNo })
  else if (logTab.value === 'title') req = listMemberTitle({ memberId: m.memberId }).then(res => ({ rows: res.data || [], total: (res.data || []).length }))
  else req = (logTab.value === 'balance' ? listMemberBalance : listMemberPoints)(logQuery)
  req.then(res => { logs.value = res.rows; logTotal.value = res.total }).finally(() => logLoading.value = false)
}
function showAdjust(row) {
  currentMember.value = row
  assets.value = null
  Object.assign(adjustForm, { target: 'PRINCIPAL', amount: undefined, reason: '' })
  adjustVisible.value = true
  loadAssets(row)
  nextTick(() => proxy.$refs.adjustRef?.clearValidate())
}
function submitAdjust() {
  proxy.$refs.adjustRef.validate(async valid => {
    if (!valid) return
    const label = { PRINCIPAL: '本金', GIFT: '赠送金', REBATE: '返利金', POINTS: '积分' }[adjustForm.target]
    const n = Number(adjustForm.amount)
    const text = adjustForm.target === 'POINTS' ? `${Math.abs(n)} 积分` : `${Math.abs(n).toFixed(2)} 元${label}`
    try { await proxy.$modal.confirm(`确定为“${currentMember.value.nickname || '微信用户'}”${n > 0 ? '增加' : '扣减'} ${text} 吗？`) } catch { return }
    adjusting.value = true
    try {
      await adjustMember(currentMember.value.memberId, { target: adjustForm.target, amount: String(adjustForm.amount), reason: adjustForm.reason.trim() })
      proxy.$modal.msgSuccess('调整成功')
      adjustVisible.value = false
      getList()
    } finally {
      adjusting.value = false
    }
  })
}

function getList() {
  loading.value = true
  listMember(proxy.addDateRange(queryParams, dateRange.value)).then(res => { members.value = res.rows; total.value = res.total }).finally(() => loading.value = false)
}
function handleQuery() { queryParams.pageNum = 1; getList() }
function resetQuery() { dateRange.value = []; proxy.resetForm('queryRef'); handleQuery() }
function handleStatusChange(row) {
  const text = row.status === '0' ? '启用' : '停用'
  const name = row.nickname || '微信用户'
  const tip = row.status === '1' ? `确定停用“${name}”吗？停用后该用户会立即退出登录，且无法再登录小程序。` : `确定启用“${name}”吗？`
  proxy.$modal.confirm(tip).then(() => changeMemberStatus(row.memberId, row.status)).then(() => proxy.$modal.msgSuccess(text + '成功')).catch(() => { row.status = row.status === '0' ? '1' : '0' })
}
getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.form-tip { color: #909399; font-size: 12px; }
.lookup-result { margin-top: 16px; }
.sub { font-size: 12px; color: #909399; }
.mb16 { margin-bottom: 16px; }
.plus { color: #67c23a; }
.minus { color: #f56c6c; }
</style>
