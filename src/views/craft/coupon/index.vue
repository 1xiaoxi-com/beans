<template>
  <div class="app-container">
    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <el-tab-pane label="优惠券模板" name="templates">
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button type="primary" plain icon="Plus" @click="handleAdd" v-hasPermi="['craft:coupon:edit']">新增优惠券</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button type="success" plain icon="Ticket" @click="openVerifyDialog" v-hasPermi="['craft:coupon:edit']">券码核销</el-button>
          </el-col>
          <el-col :span="1.5">
            <span class="list-tip">上架优惠券会在小程序「优惠券」领券中心展示；也可点「定向发券」给指定会员发新客券/生日券</span>
          </el-col>
        </el-row>

        <el-table v-loading="loading" :data="couponList">
          <el-table-column label="名称" prop="name" min-width="170" />
          <el-table-column label="类型" width="90" align="center">
            <template #default="s">{{ TYPE_LABEL[s.row.type] || s.row.type }}</template>
          </el-table-column>
          <el-table-column label="适用范围" width="90" align="center">
            <template #default="s"><el-tag size="small" :type="s.row.bizType === 'NAIL' ? 'danger' : s.row.bizType === 'BEAD' ? 'primary' : 'info'">{{ BIZ_LABEL[s.row.bizType] || '通用' }}</el-tag></template>
          </el-table-column>
          <el-table-column label="优惠内容" width="140" align="center">
            <template #default="s">
              <strong v-if="s.row.type === 'DISCOUNT'">{{ s.row.discountRate }} 折</strong>
              <strong v-else>立减 ¥{{ money(s.row.discountAmount) }}</strong>
              <div class="sub">{{ Number(s.row.minAmount) > 0 ? `满 ¥${money(s.row.minAmount)} 可用` : '无门槛' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="有效期" width="100" align="center">
            <template #default="s">领后 {{ s.row.validDays }} 天</template>
          </el-table-column>
          <el-table-column label="发放 / 限领" width="130" align="center">
            <template #default="s">
              {{ s.row.claimedCount }} / {{ s.row.totalStock === 0 ? '不限' : s.row.totalStock }}
              <div class="sub">每人限 {{ s.row.perLimit }} 张</div>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="s">
              <el-tag :type="s.row.status === '0' ? 'success' : 'info'" size="small">{{ s.row.status === '0' ? '上架中' : '已下架' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="使用说明" prop="remark" min-width="150" show-overflow-tooltip />
          <el-table-column label="操作" width="210" align="center" fixed="right">
            <template #default="s">
              <el-button link type="success" @click="openGrantDialog(s.row)" v-hasPermi="['craft:coupon:edit']">定向发券</el-button>
              <el-button link type="primary" @click="handleEdit(s.row)" v-hasPermi="['craft:coupon:edit']">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(s.row)" v-hasPermi="['craft:coupon:edit']">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
      </el-tab-pane>

      <el-tab-pane label="领取与核销记录" name="records">
        <el-form :model="recQuery" :inline="true" class="mb8">
          <el-form-item label="券码"><el-input v-model="recQuery.couponCode" placeholder="CPN..." clearable style="width:180px" @keyup.enter="getRecords" /></el-form-item>
          <el-form-item label="会员号"><el-input v-model="recQuery.memberNo" placeholder="如 D0000001" clearable style="width:140px" @keyup.enter="getRecords" /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="recQuery.status" placeholder="全部" clearable style="width:110px">
              <el-option label="待使用" value="UNUSED" />
              <el-option label="已核销" value="USED" />
              <el-option label="已过期" value="EXPIRED" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="recQuery.pageNum = 1; getRecords()">搜索</el-button>
            <el-button type="success" plain icon="Ticket" @click="openVerifyDialog" v-hasPermi="['craft:coupon:edit']">券码核销</el-button>
          </el-form-item>
        </el-form>

        <el-table v-loading="recLoading" :data="recordList">
          <el-table-column label="券码" prop="couponCode" width="180" />
          <el-table-column label="优惠券" prop="couponName" min-width="160" />
          <el-table-column label="会员" width="140">
            <template #default="s">{{ s.row.memberNickname || '微信用户' }}<div class="sub">{{ s.row.memberNo }}</div></template>
          </el-table-column>
          <el-table-column label="面值/折扣" width="120" align="center">
            <template #default="s">{{ s.row.type === 'DISCOUNT' ? `${s.row.discountRate} 折` : `¥${money(s.row.discountAmount)}` }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="s">
              <el-tag :type="s.row.status === 'UNUSED' ? 'success' : s.row.status === 'USED' ? 'info' : 'warning'" size="small">{{ REC_STATUS[s.row.status] || s.row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="领取时间" prop="claimTime" width="165" />
          <el-table-column label="到期时间" prop="expireTime" width="165" />
          <el-table-column label="核销信息" min-width="180">
            <template #default="s">{{ s.row.usedTime ? `${s.row.verifyBy} · ${s.row.usedTime}` : (s.row.verifyRemark || '—') }}</template>
          </el-table-column>
          <el-table-column label="操作" width="90" align="center">
            <template #default="s">
              <el-button v-if="s.row.status === 'UNUSED'" link type="primary" @click="quickVerify(s.row)" v-hasPermi="['craft:coupon:edit']">核销</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="recTotal > 0" :total="recTotal" v-model:page="recQuery.pageNum" v-model:limit="recQuery.pageSize" @pagination="getRecords" />
      </el-tab-pane>
    </el-tabs>

    <!-- 新增/编辑模板 -->
    <el-dialog v-model="open" :title="form.couponId ? '编辑优惠券' : '新增优惠券'" width="540px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="券名称" prop="name"><el-input v-model="form.name" maxlength="60" placeholder="如：新客拼豆立减 10 元 / 生日美甲 8.5 折" /></el-form-item>
        <el-form-item label="券类型">
          <el-radio-group v-model="form.type">
            <el-radio-button value="CASH">立减/满减券</el-radio-button>
            <el-radio-button value="DISCOUNT">折扣券</el-radio-button>
            <el-radio-button value="EXPERIENCE">体验抵扣券</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="适用业务">
          <el-radio-group v-model="form.bizType">
            <el-radio-button value="ALL">全场通用</el-radio-button>
            <el-radio-button value="BEAD">仅拼豆</el-radio-button>
            <el-radio-button value="NAIL">仅美甲</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="form.type === 'DISCOUNT'" label="折扣(1~9.9)" required>
          <el-input-number v-model="form.discountRate" :min="1" :max="9.9" :step="0.5" :precision="1" /> <span class="unit">折</span>
        </el-form-item>
        <el-form-item v-else label="立减金额(元)" required>
          <el-input-number v-model="form.discountAmount" :min="1" :max="9999" :precision="2" />
        </el-form-item>
        <el-form-item label="使用门槛(元)">
          <el-input-number v-model="form.minAmount" :min="0" :max="9999" :precision="2" /> <span class="unit">0 表示无门槛</span>
        </el-form-item>
        <el-form-item label="有效天数">
          <el-input-number v-model="form.validDays" :min="1" :max="3650" :precision="0" /> <span class="unit">天（自领取日起算）</span>
        </el-form-item>
        <el-form-item label="发放总量">
          <el-input-number v-model="form.totalStock" :min="0" :max="999999" :precision="0" /> <span class="unit">0 表示不限量</span>
        </el-form-item>
        <el-form-item label="每人限领">
          <el-input-number v-model="form.perLimit" :min="1" :max="99" :precision="0" /> <span class="unit">张</span>
        </el-form-item>
        <el-form-item label="上架状态">
          <el-radio-group v-model="form.status">
            <el-radio value="0">上架（小程序可领）</el-radio>
            <el-radio value="1">下架（仅后台可定向发）</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="使用说明"><el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" placeholder="如：到店消费出示券码核销，不可与团购叠加" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 定向发券 -->
    <el-dialog v-model="grantDialog" title="定向发放优惠券" width="480px" append-to-body destroy-on-close>
      <el-form label-width="90px">
        <el-form-item label="优惠券"><strong>{{ grantTarget?.name }}</strong></el-form-item>
        <el-form-item label="目标会员" required><member-picker v-model="grantForm.member" style="width:100%" /></el-form-item>
        <el-form-item label="发放备注"><el-input v-model="grantForm.remark" maxlength="100" placeholder="如：生日关怀 / 沉睡回访赠券" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="grantDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitGrant">确认发放</el-button>
      </template>
    </el-dialog>

    <!-- 券码核销 -->
    <el-dialog v-model="verifyDialog" title="门店优惠券核销" width="460px" append-to-body destroy-on-close>
      <el-form label-width="88px">
        <el-form-item label="核销券码" required><el-input v-model="verifyForm.couponCode" placeholder="请输入或扫描顾客出示的 CPN... 券码" maxlength="32" /></el-form-item>
        <el-form-item label="核销备注"><el-input v-model="verifyForm.remark" maxlength="100" placeholder="选填，如关联台位/消费说明" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="verifyDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitVerify">确认核销</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftCoupon">
import { addCoupon, delCoupon, grantCoupon, listCoupon, listCouponRecords, updateCoupon, verifyCoupon } from '@/api/craft/coupon'
import MemberPicker from '@/views/craft/table/components/MemberPicker.vue'

const { proxy } = getCurrentInstance()
const TYPE_LABEL = { CASH: '立减券', DISCOUNT: '折扣券', EXPERIENCE: '体验券' }
const BIZ_LABEL = { ALL: '全场通用', BEAD: '仅拼豆', NAIL: '仅美甲' }
const REC_STATUS = { UNUSED: '待使用', USED: '已核销', EXPIRED: '已过期' }

const activeTab = ref('templates')
const loading = ref(false)
const recLoading = ref(false)
const submitting = ref(false)
const couponList = ref([])
const total = ref(0)
const queryParams = reactive({ pageNum: 1, pageSize: 10 })
const recordList = ref([])
const recTotal = ref(0)
const recQuery = reactive({ pageNum: 1, pageSize: 10, couponCode: undefined, memberNo: undefined, status: undefined })

const open = ref(false)
const formRef = ref()
const form = ref({})
const rules = { name: [{ required: true, message: '请填写优惠券名称', trigger: 'blur' }] }

const grantDialog = ref(false)
const grantTarget = ref(null)
const grantForm = reactive({ member: null, remark: '' })

const verifyDialog = ref(false)
const verifyForm = reactive({ couponCode: '', remark: '' })

function money(v) { return Number(v || 0).toFixed(2) }
function getList() {
  loading.value = true
  listCoupon(queryParams).then(res => { couponList.value = res.rows || []; total.value = res.total || 0 }).finally(() => { loading.value = false })
}
function getRecords() {
  recLoading.value = true
  listCouponRecords(recQuery).then(res => { recordList.value = res.rows || []; recTotal.value = res.total || 0 }).finally(() => { recLoading.value = false })
}
function onTabChange(name) { if (name === 'records') getRecords(); else getList() }

function handleAdd() {
  form.value = { couponId: undefined, name: '', type: 'CASH', bizType: 'ALL', discountAmount: 10, discountRate: 8.5, minAmount: 0, validDays: 30, totalStock: 0, perLimit: 1, status: '0', remark: '' }
  open.value = true
}
function handleEdit(row) {
  form.value = { ...row, discountAmount: Number(row.discountAmount || 0), discountRate: row.discountRate ? Number(row.discountRate) : 8.5, minAmount: Number(row.minAmount || 0) }
  open.value = true
}
function submitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    submitting.value = true
    const req = form.value.couponId ? updateCoupon(form.value) : addCoupon(form.value)
    req.then(() => { proxy.$modal.msgSuccess('保存成功'); open.value = false; getList() }).finally(() => { submitting.value = false })
  })
}
function handleDelete(row) {
  proxy.$modal.confirm(`确定删除优惠券「${row.name}」吗？已领取的券不受影响。`).then(() => delCoupon(row.couponId)).then(() => { proxy.$modal.msgSuccess('已删除'); getList() }).catch(() => {})
}
function openGrantDialog(row) {
  grantTarget.value = row
  Object.assign(grantForm, { member: null, remark: '' })
  grantDialog.value = true
}
function submitGrant() {
  if (!grantForm.member?.memberId) return proxy.$modal.msgWarning('请选择目标会员')
  submitting.value = true
  grantCoupon({ couponId: grantTarget.value.couponId, memberId: grantForm.member.memberId, remark: grantForm.remark || undefined })
    .then(res => { proxy.$modal.msgSuccess(`发放成功，券码：${res.data?.couponCode || ''}`); grantDialog.value = false; getList() })
    .finally(() => { submitting.value = false })
}
function openVerifyDialog() {
  Object.assign(verifyForm, { couponCode: '', remark: '' })
  verifyDialog.value = true
}
function quickVerify(row) {
  Object.assign(verifyForm, { couponCode: row.couponCode, remark: '' })
  verifyDialog.value = true
}
function submitVerify() {
  if (!verifyForm.couponCode?.trim()) return proxy.$modal.msgWarning('请输入核销券码')
  submitting.value = true
  verifyCoupon({ couponCode: verifyForm.couponCode.trim(), remark: verifyForm.remark?.trim() || undefined })
    .then(res => { proxy.$modal.msgSuccess(`核销成功：${res.data?.couponName || ''}`); verifyDialog.value = false; getRecords() })
    .finally(() => { submitting.value = false })
}

getList()
</script>

<style scoped>
.list-tip { line-height: 32px; color: #909399; font-size: 12px; }
.sub { font-size: 12px; color: #909399; }
.unit { margin-left: 8px; font-size: 12px; color: #909399; }
</style>
