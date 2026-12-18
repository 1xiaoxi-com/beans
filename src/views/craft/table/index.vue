<template>
  <div class="app-container table-page">
    <div class="page-head">
      <div class="head-actions">
        <el-button icon="Refresh" :disabled="editing" :loading="loading" @click="loadData">刷新</el-button>
        <el-button v-if="!editing" type="primary" plain icon="Edit" @click="startEditing" v-hasPermi="['craft:table:edit']">编辑布局</el-button>
        <template v-else>
          <el-button icon="Plus" @click="addArea">新增区域</el-button>
          <el-button icon="Plus" @click="addSeat">新增台位</el-button>
          <el-button icon="Delete" @click="removeArea">删除区域</el-button>
          <el-button @click="cancelEditing">取消编辑</el-button>
          <el-button type="primary" icon="Check" :loading="saving" @click="saveLayout" v-hasPermi="['craft:table:edit']">保存布局</el-button>
        </template>
      </div>
    </div>

    <div class="workspace" :class="{ editing }">
      <section class="map-card" v-loading="loading">
        <div class="map-toolbar">
          <el-tabs v-model="activeFloorId" class="floor-tabs" @tab-change="changeFloor">
            <el-tab-pane v-for="floor in floors" :key="floor.floorId" :label="floor.floorName" :name="String(floor.floorId)" />
          </el-tabs>
          <div class="legend">
            <span v-for="item in statusOptions" :key="item.value"><i :style="{ background: item.color }" />{{ item.label }}</span>
          </div>
        </div>
        <div ref="sceneRef" class="scene" :class="{ draggable: editing }">
          <div v-if="!loading && !currentSeats.length" class="empty-map">当前楼层暂无台位</div>
          <div v-if="editing" class="edit-tip">拖动台位调整坐标，点击台位编辑属性<template v-if="pendingDeleteCount"> · 待删除 {{ pendingDeleteCount }} 项</template></div>
        </div>
      </section>

      <aside v-if="editing" class="edit-panel">
        <template v-if="selectedSeat">
          <div class="panel-title"><strong>{{ selectedSeat.seatName || '未命名台位' }}</strong><el-tag size="small" :type="selectedSeat.seatId ? 'primary' : 'success'">{{ selectedSeat.seatId ? '编辑中' : '未保存' }}</el-tag></div>
          <el-form label-position="top" :model="selectedSeat">
            <el-form-item label="台位名称"><el-input v-model="selectedSeat.seatName" @input="renderLayout" /></el-form-item>
            <el-form-item label="所属区域">
              <el-select :model-value="selectedAreaIndex" style="width: 100%" @change="moveSeatArea">
                <el-option v-for="item in areaOptions" :key="item.index" :label="`${item.area.areaName}（${item.area.bizType === 'NAIL' ? '美甲' : '拼豆'}）`" :value="item.index" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="selectedArea" label="区域业务类型（整个区域生效）">
              <el-radio-group v-model="selectedArea.bizType">
                <el-radio-button value="BEAD">拼豆 · 按时长匹配</el-radio-button>
                <el-radio-button value="NAIL">美甲 · 手动选套餐</el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-row :gutter="12">
              <el-col :span="12"><el-form-item label="容量"><el-input-number v-model="selectedSeat.capacity" :min="1" controls-position="right" @change="renderLayout" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="旋转角度"><el-input-number v-model="selectedSeat.rotation" :step="5" controls-position="right" @change="renderLayout" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="宽度"><el-input-number v-model="selectedSeat.width" :min="20" controls-position="right" @change="renderLayout" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="高度"><el-input-number v-model="selectedSeat.height" :min="20" controls-position="right" @change="renderLayout" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="X 坐标"><el-input-number v-model="selectedSeat.x" :min="0" controls-position="right" @change="renderLayout" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="Y 坐标"><el-input-number v-model="selectedSeat.y" :min="0" controls-position="right" @change="renderLayout" /></el-form-item></el-col>
            </el-row>
            <el-form-item label="启用状态">
              <el-switch v-model="selectedSeat.enabled" inline-prompt active-text="启" inactive-text="停" @change="seatEnabledChanged" />
              <span class="panel-status"><i :style="{ background: statusMeta(effectiveStatus(selectedSeat)).color }" />{{ statusMeta(effectiveStatus(selectedSeat)).label }}</span>
            </el-form-item>
          </el-form>
          <el-alert v-if="effectiveStatus(selectedSeat) === 'UNUSED'" title="该台位尚未使用" description="开启启用状态并保存布局后，台位才会变为空闲、可开台与预约。" type="info" :closable="false" show-icon />
          <el-button type="danger" plain class="full-button remove-button" @click="removeSeat">{{ selectedSeat.seatId ? '删除台位（保存后生效）' : '移除未保存台位' }}</el-button>
        </template>
        <el-empty v-else description="点击一个台位进行编辑" :image-size="88" />
      </aside>
    </div>

    <el-drawer v-model="drawerVisible" :title="selectedSeat?.seatName || '台位详情'" size="400px" append-to-body>
      <template v-if="selectedSeat">
        <div class="seat-summary">
          <span class="status-dot" :style="{ background: statusMeta(effectiveStatus(selectedSeat)).color }" />
          <strong>{{ statusMeta(effectiveStatus(selectedSeat)).label }}</strong>
          <span>{{ selectedSeat.floorName || currentFloor?.floorName }} · {{ selectedSeat.areaName }} · {{ selectedSeat.capacity }} 人位</span>
        </div>

        <el-form v-if="['FREE', 'RESERVED'].includes(effectiveStatus(selectedSeat))" label-position="top">
          <el-form-item label="开台时长">
            <el-radio-group v-model="timedOpening">
              <el-radio-button :value="false">全天（不计时）</el-radio-button>
              <el-radio-button :value="true">限时</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="timedOpening" label="时长（分钟）">
            <el-input-number v-model="openForm.durationMinutes" :min="1" :max="1440" :precision="0" placeholder="未填写则为全天" />
          </el-form-item>
        </el-form>

        <el-form v-if="['FREE', 'RESERVED'].includes(effectiveStatus(selectedSeat))" label-position="top">
          <el-form-item label="关联会员（扫会员码后结算时按套餐发积分）">
            <member-picker v-model="openMember" style="width:100%" />
          </el-form-item>
          <el-form-item v-if="selectedSeat.bizType === 'NAIL'" label="服务美甲师（选填）">
            <el-select v-model="openForm.technicianId" placeholder="请选择美甲师" clearable style="width:100%">
              <el-option v-for="t in technicianOptions" :key="t.technicianId" :label="t.title ? `${t.name}（${t.title}）` : t.name" :value="t.technicianId" />
            </el-select>
          </el-form-item>
        </el-form>

        <template v-if="effectiveStatus(selectedSeat) === 'FREE'">
          <h4>开台</h4>
          <el-form label-position="top">
            <el-form-item label="客户姓名（选填）"><el-input v-model="openForm.customerName" maxlength="50" /></el-form-item>
            <el-form-item label="手机号（选填）"><el-input v-model="openForm.phone" maxlength="20" /></el-form-item>
          </el-form>
          <el-button type="primary" class="full-button" :loading="submitting" @click="handleOpen()" v-hasPermi="['craft:table:open']">立即开台</el-button>
          <el-divider v-hasPermi="['craft:table:edit']">或</el-divider>
          <el-button class="full-button" icon="Calendar" @click="showBookingDialog" v-hasPermi="['craft:table:edit']">新增预约</el-button>
        </template>

        <template v-else-if="effectiveStatus(selectedSeat) === 'RESERVED'">
          <h4>选择待核销预约</h4>
          <div v-loading="bookingLoading" class="booking-list">
            <div v-for="item in reservedBookings" :key="item.bookingId" class="booking-item" :class="{ selected: openForm.bookingId === item.bookingId }" @click="selectBooking(item)">
              <div><strong>{{ item.customerName }}</strong><span>{{ item.phone }}</span></div>
              <small>{{ item.startTime }} 至 {{ item.endTime }}</small>
              <small v-if="item.memberId">会员：{{ bookingMemberText(item) }}</small>
              <el-button link type="danger" @click.stop="handleCancelBooking(item)" v-hasPermi="['craft:table:edit']">取消预约</el-button>
            </div>
            <el-empty v-if="!bookingLoading && !reservedBookings.length" description="暂无待核销预约" :image-size="70" />
          </div>
          <div v-if="selectedBooking?.groupNo && (groupLoading || groupBookings.length)" v-loading="groupLoading" class="booking-group">
            <strong v-if="groupBookings.length">同组共 {{ groupBookings.length }} 人</strong>
            <p v-for="item in groupBookings" :key="item.bookingId">
              <span>{{ item.seatId ? `${item.floorName} · ${item.seatName}` : '不占台位' }}<el-tag v-if="item.bookingId === openForm.bookingId" size="small" disable-transitions>本台</el-tag></span>
              <span>{{ groupStatusLabel(item.status) }}</span>
            </p>
          </div>
          <div v-if="selectedBooking?.memberId && !openMember" class="booking-member">
            <span>预约会员：{{ bookingMemberText(selectedBooking) }}</span>
            <el-checkbox v-model="inheritBookingMember">开台时关联该会员</el-checkbox>
          </div>
          <el-button type="primary" class="full-button" :disabled="!openForm.bookingId" :loading="submitting" @click="handleOpen(openForm.bookingId)" v-hasPermi="['craft:table:open']">核销并开台</el-button>
        </template>

        <template v-else-if="effectiveStatus(selectedSeat) === 'OCCUPIED'">
          <div class="timer-summary" :class="{ expired: selectedSeat.plannedEndTime && selectedSeat.plannedEndTime <= now }">
            {{ timerText(selectedSeat) }}
          </div>
          <el-alert title="台位正在使用中" description="结束台位时选择支付渠道并结算，关联会员的按匹配套餐发放积分。" type="warning" :closable="false" show-icon />
          <el-button type="danger" class="full-button close-button" @click="handleClose" v-hasPermi="['craft:table:close']">结束台位并结算</el-button>
          <div class="occupied-ops" v-hasPermi="['craft:table:open']">
            <el-button plain icon="Switch" @click="openTransferDialog">换台</el-button>
            <el-button plain icon="Timer" @click="openTimerDialog">修改计时</el-button>
            <el-button type="warning" plain icon="CircleClose" @click="openVoidDialog">作废开台</el-button>
          </div>
        </template>

        <el-alert v-else-if="effectiveStatus(selectedSeat) === 'UNUSED'" title="该台位尚未使用" description="请在「编辑布局」中启用该台位并保存后，再进行开台或预约。" type="info" :closable="false" show-icon />
        <el-alert v-else title="该台位已停用" type="info" :closable="false" show-icon />
      </template>
    </el-drawer>

    <settle-dialog v-model="settleVisible" :seat-id="selectedSeat?.seatId" @settled="onSettled" />

    <el-dialog v-model="bookingDialog" title="新增台位预约" width="520px" append-to-body destroy-on-close>
      <el-form ref="bookingFormRef" :model="bookingForm" :rules="bookingRules" label-width="88px">
        <el-form-item label="预约台位"><el-input :model-value="selectedSeat?.seatName" disabled /></el-form-item>
        <el-form-item label="客户姓名" prop="customerName"><el-input v-model="bookingForm.customerName" maxlength="50" /></el-form-item>
        <el-form-item label="手机号" prop="phone"><el-input v-model="bookingForm.phone" maxlength="20" /></el-form-item>
        <el-form-item label="预约时间" prop="timeRange">
          <el-date-picker v-model="bookingForm.timeRange" type="datetimerange" start-placeholder="开始时间" end-placeholder="结束时间" value-format="YYYY-MM-DD HH:mm:ss" :disabled-date="disablePastDate" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="bookingDialog = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitBooking">确定预约</el-button></template>
    </el-dialog>

    <el-dialog v-model="transferDialog" title="台位换台" width="460px" append-to-body destroy-on-close>
      <el-form label-width="88px">
        <el-form-item label="当前台位"><el-input :model-value="selectedSeat?.seatName" disabled /></el-form-item>
        <el-form-item label="目标空闲台" required>
          <el-select v-model="transferTargetId" placeholder="请选择同业务类型空闲台位" filterable style="width: 100%">
            <el-option v-for="s in transferableSeats" :key="s.seatId" :label="`${s.floorName} · ${s.areaName} · ${s.seatName}`" :value="s.seatId" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="transferDialog = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitTransfer">确定换台</el-button></template>
    </el-dialog>

    <el-dialog v-model="timerDialog" title="修改开台计时" width="460px" append-to-body destroy-on-close>
      <el-form label-width="96px">
        <el-form-item label="当前台位"><el-input :model-value="selectedSeat?.seatName" disabled /></el-form-item>
        <el-form-item label="计时方式">
          <el-radio-group v-model="timerForm.timed">
            <el-radio :value="false">全天不计时</el-radio>
            <el-radio :value="true">按总时长计时</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="timerForm.timed" label="总时长(分钟)" required>
          <el-input-number v-model="timerForm.durationMinutes" :min="1" :max="1440" :step="30" />
          <div class="quick-mins">
            <el-button size="small" @click="timerForm.durationMinutes = Math.min(1440, (timerForm.durationMinutes || 60) + 30)">+30分</el-button>
            <el-button size="small" @click="timerForm.durationMinutes = Math.min(1440, (timerForm.durationMinutes || 60) + 60)">+1小时</el-button>
            <el-button size="small" @click="timerForm.durationMinutes = Math.min(1440, (timerForm.durationMinutes || 60) + 120)">+2小时</el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer><el-button @click="timerDialog = false">取消</el-button><el-button type="primary" :loading="submitting" @click="submitTimer">保存计时</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup name="CraftTable">
import * as THREE from 'three'
import freeSvg from '@/assets/images/table-free.svg'
import reservedSvg from '@/assets/images/table-reserved.svg'
import occupiedSvg from '@/assets/images/table-occupied.svg'
import disabledSvg from '@/assets/images/table-disabled.svg'
import unusedSvg from '@/assets/images/table-unused.svg'
import { addTableBooking, cancelTableBooking, getTableLayout, listTable, listTableBooking, openTable, saveTableLayout, transferTableSeat, updateTableTimer, voidTableSession } from '@/api/craft/table'
import { listTechnicianOptions } from '@/api/craft/technician'
import MemberPicker from './components/MemberPicker.vue'
import SettleDialog from './components/SettleDialog.vue'

const { proxy } = getCurrentInstance()
const sceneRef = ref()
const bookingFormRef = ref()
const loading = ref(false)
const saving = ref(false)
const submitting = ref(false)
const bookingLoading = ref(false)
const editing = ref(false)
const drawerVisible = ref(false)
const bookingDialog = ref(false)
const transferDialog = ref(false)
const transferTargetId = ref(null)
const timerDialog = ref(false)
const timerForm = reactive({ timed: false, durationMinutes: 120 })
const activeFloorId = ref('1')
const floors = ref([])
const layoutSnapshot = ref([])
const selectedSeat = ref(null)
const reservedBookings = ref([])
const technicianOptions = ref([])
const openForm = reactive({ bookingId: null, customerName: '', phone: '', durationMinutes: null, technicianId: null })
const timedOpening = ref(false)
const openMember = ref(null)
const groupBookings = ref([])
const groupLoading = ref(false)
const inheritBookingMember = ref(true)
const settleVisible = ref(false)
const now = ref(Date.now())
let timerInterval
const bookingForm = reactive({ customerName: '', phone: '', timeRange: [] })
const bookingRules = {
  customerName: [{ required: true, message: '请输入客户姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  timeRange: [{ required: true, type: 'array', min: 2, message: '请选择预约起止时间', trigger: 'change' }]
}
const statusOptions = [
  { value: 'UNUSED', label: '未使用', color: '#94a3b8', image: unusedSvg },
  { value: 'FREE', label: '空闲', color: '#568774', image: freeSvg },
  { value: 'RESERVED', label: '已预约', color: '#8973a6', image: reservedSvg },
  { value: 'OCCUPIED', label: '使用中', color: '#bd7050', image: occupiedSvg },
  { value: 'DISABLED', label: '已停用', color: '#979fa7', image: disabledSvg }
]
const groupStatusLabels = { RESERVED: '待开台', CHECKED_IN: '已开台', COMPLETED: '已完成', CANCELLED: '已取消', EXPIRED: '已过期' }

const currentFloor = computed(() => floors.value.find(item => String(item.floorId) === activeFloorId.value))
const visibleAreas = computed(() => (currentFloor.value?.areas || []).filter(area => !area._deleted))
const areaOptions = computed(() => (currentFloor.value?.areas || []).map((area, index) => ({ area, index })).filter(item => !item.area._deleted))
const currentSeats = computed(() => visibleAreas.value.flatMap(area => (area.seats || []).filter(seat => !seat._deleted).map(seat => ({ seat, area }))))
const selectedArea = computed(() => findAreaOfSeat(selectedSeat.value))
const selectedAreaIndex = computed(() => (currentFloor.value?.areas || []).findIndex(area => (area.seats || []).includes(selectedSeat.value)))
const selectedBooking = computed(() => reservedBookings.value.find(item => item.bookingId === openForm.bookingId))
const transferableSeats = computed(() => {
  if (!selectedSeat.value) return []
  const biz = selectedSeat.value.bizType || 'BEAD'
  return floors.value.flatMap(floor => (floor.areas || []).filter(a => !a._deleted).flatMap(area =>
    (area.seats || []).filter(s => !s._deleted && s.seatId !== selectedSeat.value.seatId && effectiveStatus(s) === 'FREE' && (area.bizType || 'BEAD') === biz)
      .map(s => ({ ...s, floorName: floor.floorName, areaName: area.areaName }))
  ))
})
const pendingDeleteCount = computed(() => {
  const areas = floors.value.flatMap(floor => floor.areas || [])
  const seats = areas.flatMap(area => area.seats || [])
  return areas.filter(area => area._deleted && area.areaId).length + seats.filter(seat => seat._deleted && seat.seatId).length
})

/** 台位的展示状态：未启用时区分「未使用」与「已停用」，其余交由后端推导的 status。 */
function effectiveStatus(seat) {
  if (!seat) return 'DISABLED'
  if (seat.enabled === false) return seat.status === 'UNUSED' ? 'UNUSED' : 'DISABLED'
  return seat.status
}
function statusMeta(status) { return statusOptions.find(item => item.value === status) || statusOptions[statusOptions.length - 1] }
function liveSeats(area) { return (area.seats || []).filter(seat => !seat._deleted) }
function findAreaOfSeat(seat) { return (currentFloor.value?.areas || []).find(area => (area.seats || []).includes(seat)) }
function deepCopy(value) { return JSON.parse(JSON.stringify(value)) }
function timerText(seat) {
  if (!seat.plannedEndTime) return '全天 · 不计时'
  const seconds = Math.ceil((Number(seat.plannedEndTime) - now.value) / 1000)
  if (seconds <= 0) return '已到时'
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor(seconds % 3600 / 60)
  return `剩余 ${[hours, minutes, seconds % 60].map(value => String(value).padStart(2, '0')).join(':')}`
}

function updateTimerLabels() {
  now.value = Date.now()
  mapGroup?.children.forEach(mesh => {
    const seat = mesh.userData.seat
    if (seat?.status !== 'OCCUPIED') return
    if (mesh.userData.timerLabel) {
      mesh.remove(mesh.userData.timerLabel)
      disposeObject(mesh.userData.timerLabel)
    }
    const label = makeLabel(timerText(seat), seat.plannedEndTime && seat.plannedEndTime <= now.value ? '#dc2626' : '#334155', 18)
    label.position.set(0, 9, Math.min(Number(seat.width), Number(seat.height)) * 0.48)
    mesh.userData.timerLabel = label
    mesh.add(label)
  })
}

let scene
let camera
let renderer
let mapGroup
let ground
let resizeObserver
let animationId
let raycaster
let pointer
let draggedSeat
let dragOffset = new THREE.Vector3()
let moved = false
const seatTextures = new Map()

function initThree() {
  if (!sceneRef.value || renderer) return
  scene = new THREE.Scene()
  scene.background = new THREE.Color(0xf4f7fb)
  camera = new THREE.OrthographicCamera(-400, 400, 250, -250, 1, 2000)
  camera.position.set(0, 800, 0)
  camera.up.set(0, 0, -1)
  camera.lookAt(0, 0, 0)
  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.domElement.setAttribute('aria-label', '台位平面布局图')
  sceneRef.value.appendChild(renderer.domElement)
  const textureLoader = new THREE.TextureLoader()
  statusOptions.forEach(item => {
    const texture = textureLoader.load(item.image, () => renderLayout())
    texture.colorSpace = THREE.SRGBColorSpace
    seatTextures.set(item.value, texture)
  })
  raycaster = new THREE.Raycaster()
  pointer = new THREE.Vector2()
  renderer.domElement.addEventListener('pointerdown', onPointerDown)
  renderer.domElement.addEventListener('pointermove', onPointerMove)
  renderer.domElement.addEventListener('pointerup', onPointerUp)
  renderer.domElement.addEventListener('pointercancel', onPointerUp)
  resizeObserver = new ResizeObserver(resizeScene)
  resizeObserver.observe(sceneRef.value)
  resizeScene()
  animate()
}

function animate() {
  animationId = requestAnimationFrame(animate)
  renderer?.render(scene, camera)
}

function resizeScene() {
  if (!renderer || !sceneRef.value) return
  const width = Math.max(sceneRef.value.clientWidth, 1)
  const height = Math.max(sceneRef.value.clientHeight, 1)
  renderer.setSize(width, height, false)
  fitCamera(width, height)
}

function fitCamera(viewWidth, viewHeight) {
  if (!camera) return
  const seats = currentSeats.value.map(item => item.seat)
  const contentWidth = Math.max(800, ...seats.map(seat => Number(seat.x) + Number(seat.width) + 80))
  const contentHeight = Math.max(500, ...seats.map(seat => Number(seat.y) + Number(seat.height) + 80))
  const contentAspect = contentWidth / contentHeight
  const viewAspect = viewWidth / viewHeight
  const visibleWidth = viewAspect > contentAspect ? contentHeight * viewAspect : contentWidth
  const visibleHeight = viewAspect > contentAspect ? contentHeight : contentWidth / viewAspect
  camera.left = -visibleWidth / 2
  camera.right = visibleWidth / 2
  camera.top = visibleHeight / 2
  camera.bottom = -visibleHeight / 2
  camera.position.set(contentWidth / 2 - 40, 800, contentHeight / 2 - 40)
  camera.lookAt(contentWidth / 2 - 40, 0, contentHeight / 2 - 40)
  camera.updateProjectionMatrix()
}

function makeLabel(text, color = '#334155', fontSize = 30) {
  const canvas = document.createElement('canvas')
  const context = canvas.getContext('2d')
  context.font = `600 ${fontSize}px sans-serif`
  const width = Math.ceil(context.measureText(text).width + 28)
  canvas.width = width
  canvas.height = fontSize + 20
  context.font = `600 ${fontSize}px sans-serif`
  context.textAlign = 'center'
  context.textBaseline = 'middle'
  context.fillStyle = color
  context.fillText(text, width / 2, canvas.height / 2)
  const texture = new THREE.CanvasTexture(canvas)
  texture.colorSpace = THREE.SRGBColorSpace
  const sprite = new THREE.Sprite(new THREE.SpriteMaterial({ map: texture, transparent: true, depthTest: false }))
  sprite.scale.set(width * 0.65, canvas.height * 0.65, 1)
  return sprite
}

function disposeObject(object) {
  object.traverse(child => {
    child.geometry?.dispose()
    const materials = child.material ? (Array.isArray(child.material) ? child.material : [child.material]) : []
    materials.forEach(material => { if (material.map && ![...seatTextures.values()].includes(material.map)) material.map.dispose(); material.dispose() })
  })
}

function renderLayout() {
  if (!scene || !currentFloor.value) return
  if (mapGroup) { scene.remove(mapGroup); disposeObject(mapGroup) }
  if (ground) { scene.remove(ground); disposeObject(ground) }
  mapGroup = new THREE.Group()
  currentSeats.value.forEach(({ seat }) => {
    const state = statusMeta(effectiveStatus(seat))
    const imageSize = Math.min(Number(seat.width), Number(seat.height))
    const geometry = new THREE.PlaneGeometry(imageSize, imageSize)
    geometry.rotateX(-Math.PI / 2)
    const material = new THREE.MeshBasicMaterial({ map: seatTextures.get(state.value), transparent: true, side: THREE.DoubleSide, depthWrite: false })
    const mesh = new THREE.Mesh(geometry, material)
    mesh.position.set(Number(seat.x) + Number(seat.width) / 2, 7, Number(seat.y) + Number(seat.height) / 2)
    mesh.rotation.y = -THREE.MathUtils.degToRad(Number(seat.rotation) || 0)
    mesh.userData.seat = seat
    if (selectedSeat.value === seat) {
      const edges = new THREE.LineSegments(new THREE.EdgesGeometry(geometry), new THREE.LineBasicMaterial({ color: 0x409eff }))
      mesh.add(edges)
    }
    const label = makeLabel(`${seat.seatName} · ${seat.capacity}人`, '#334155', 18)
    label.position.set(0, 8, -imageSize * 0.1)
    label.userData.ignoreRaycast = true
    mesh.add(label)
    mapGroup.add(mesh)
  })
  ;(visibleAreas.value || []).forEach(area => {
    const seats = liveSeats(area)
    if (!seats.length) return
    const minX = Math.min(...seats.map(seat => Number(seat.x)))
    const minY = Math.min(...seats.map(seat => Number(seat.y)))
    const label = makeLabel(area.areaName, '#64748b', 24)
    label.position.set(minX, 3, Math.max(18, minY - 28))
    mapGroup.add(label)
  })
  scene.add(mapGroup)
  updateTimerLabels()
  ground = new THREE.Mesh(new THREE.PlaneGeometry(4000, 3000), new THREE.MeshBasicMaterial({ visible: false, side: THREE.DoubleSide }))
  ground.rotation.x = -Math.PI / 2
  ground.position.set(1000, 0, 750)
  scene.add(ground)
  resizeScene()
}

function setPointer(event) {
  const rect = renderer.domElement.getBoundingClientRect()
  pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  raycaster.setFromCamera(pointer, camera)
}

function seatIntersection(event) {
  setPointer(event)
  return raycaster.intersectObjects(mapGroup?.children || [], false).find(hit => hit.object.userData.seat)
}

function onPointerDown(event) {
  const hit = seatIntersection(event)
  if (!hit) return
  const seat = hit.object.userData.seat
  selectSeat(seat)
  if (!editing.value) return
  draggedSeat = seat
  moved = false
  const groundHit = raycaster.intersectObject(ground)[0]
  if (groundHit) dragOffset.copy(groundHit.point).sub(hit.object.position)
  renderer.domElement.setPointerCapture(event.pointerId)
}

function onPointerMove(event) {
  if (!editing.value || !draggedSeat) return
  setPointer(event)
  const hit = raycaster.intersectObject(ground)[0]
  if (!hit) return
  draggedSeat.x = Math.max(0, Math.round(hit.point.x - dragOffset.x - Number(draggedSeat.width) / 2))
  draggedSeat.y = Math.max(0, Math.round(hit.point.z - dragOffset.z - Number(draggedSeat.height) / 2))
  moved = true
  renderLayout()
}

function onPointerUp(event) {
  if (draggedSeat && renderer.domElement.hasPointerCapture(event.pointerId)) renderer.domElement.releasePointerCapture(event.pointerId)
  draggedSeat = null
  moved = false
}

function selectSeat(seat) {
  selectedSeat.value = seat
  openForm.bookingId = null
  openForm.customerName = ''
  openForm.phone = ''
  openForm.durationMinutes = null
  openForm.technicianId = null
  timedOpening.value = false
  openMember.value = null
  inheritBookingMember.value = true
  loadGroupBookings()
  renderLayout()
  if (!editing.value) {
    drawerVisible.value = true
    if (effectiveStatus(seat) === 'RESERVED') loadBookings(seat.seatId)
  }
}

async function loadData() {
  loading.value = true
  try {
    const [layoutRes, seatRes] = await Promise.all([getTableLayout(), listTable({})])
    listTechnicianOptions().then(res => { technicianOptions.value = res.data || [] }).catch(() => {})
    const states = new Map((seatRes.data || []).map(seat => [String(seat.seatId), seat]))
    floors.value = (layoutRes.data || []).map(floor => ({
      ...floor,
      areas: (floor.areas || []).map(area => ({
        ...area,
        seats: (area.seats || []).map(seat => ({ ...seat, ...states.get(String(seat.seatId)) }))
      }))
    }))
    if (!floors.value.some(floor => String(floor.floorId) === activeFloorId.value)) activeFloorId.value = String(floors.value[0]?.floorId || '1')
    selectedSeat.value = null
    drawerVisible.value = false
    await nextTick()
    initThree()
    renderLayout()
  } finally {
    loading.value = false
  }
}

function changeFloor() {
  selectedSeat.value = null
  drawerVisible.value = false
  nextTick(renderLayout)
}

function startEditing() {
  layoutSnapshot.value = deepCopy(floors.value)
  editing.value = true
  drawerVisible.value = false
  selectedSeat.value = null
  nextTick(() => { resizeScene(); renderLayout() })
}

function cancelEditing() {
  floors.value = deepCopy(layoutSnapshot.value)
  editing.value = false
  selectedSeat.value = null
  nextTick(() => { resizeScene(); renderLayout() })
}

async function saveLayout() {
  const allAreas = floors.value.flatMap(floor => floor.areas || [])
  const allSeats = allAreas.flatMap(area => area.seats || [])
  const keptSeats = allSeats.filter(seat => !seat._deleted)
  const names = keptSeats.map(seat => seat.seatName?.trim())
  if (new Set(names).size !== keptSeats.length) return proxy.$modal.msgError('台位名称不能重复')
  const invalid = keptSeats.find(seat => !seat.seatName?.trim() || Number(seat.width) <= 0 || Number(seat.height) <= 0 || Number(seat.capacity) <= 0)
  if (invalid) return proxy.$modal.msgError('请完整填写台位名称、宽高和容量')
  const deletedSeatIds = allSeats.filter(seat => seat._deleted && seat.seatId).map(seat => seat.seatId)
  const deletedAreaIds = allAreas.filter(area => area._deleted && area.areaId).map(area => area.areaId)
  if (deletedSeatIds.length || deletedAreaIds.length) {
    try {
      await proxy.$modal.confirm(`本次保存将删除 ${deletedSeatIds.length} 个台位、${deletedAreaIds.length} 个区域，是否继续？`)
    } catch {
      return
    }
  }
  // 只提交保留的节点，删除项通过 ID 列表交给后端在同一事务内软删除。
  const payloadFloors = floors.value.map(floor => ({
    ...floor,
    areas: (floor.areas || []).filter(area => !area._deleted).map(area => ({
      ...area,
      seats: (area.seats || []).filter(seat => !seat._deleted)
    }))
  }))
  saving.value = true
  try {
    await saveTableLayout({ floors: payloadFloors, deletedSeatIds, deletedAreaIds })
    proxy.$modal.msgSuccess('两层布局已保存')
    editing.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function addArea() {
  try {
    const { value } = await proxy.$prompt('请输入新区域名称', '新增区域', { inputValidator: value => !!value?.trim() || '请输入区域名称' })
    currentFloor.value.areas ||= []
    currentFloor.value.areas.push({ areaId: null, areaName: value.trim(), bizType: 'BEAD', sortOrder: currentFloor.value.areas.length + 1, seats: [] })
    selectedSeat.value = null
    renderLayout()
    proxy.$modal.msgSuccess('区域已添加，可通过新增台位使用；保存布局后生效')
  } catch { /* Dialog cancelled. */ }
}

function addSeat() {
  const area = findAreaOfSeat(selectedSeat.value) || visibleAreas.value.at(-1)
  if (!area) return proxy.$modal.msgWarning('请先新增区域')
  const names = new Set(floors.value.flatMap(floor => floor.areas || []).flatMap(area => area.seats || []).map(seat => seat.seatName))
  let number = 1
  while (names.has(`${currentFloor.value.floorNo}F-${number}`)) number++
  // 新增台位默认未使用：尚未摆好位置的台位不应该被当成可开台的空闲台位。
  const seat = { seatId: null, floorId: currentFloor.value.floorId, areaId: area.areaId, areaName: area.areaName, seatName: `${currentFloor.value.floorNo}F-${number}`, x: 40 + (currentSeats.value.length % 5) * 140, y: 60 + Math.floor(currentSeats.value.length / 5) * 150, width: 120, height: 120, rotation: 0, capacity: 1, enabled: false, status: 'UNUSED' }
  area.seats ||= []
  area.seats.push(seat)
  selectedSeat.value = area.seats[area.seats.length - 1]
  renderLayout()
  proxy.$modal.msgSuccess('台位已新增，状态为「未使用」；调整位置后开启启用状态并保存布局')
}

function removeSeat() {
  const seat = selectedSeat.value
  const area = findAreaOfSeat(seat)
  if (!area) return
  if (seat.seatId) {
    // 已保存的台位走软删除，保留开台流水与预约的外键；取消编辑即整批作废。
    seat._deleted = true
  } else {
    area.seats.splice(area.seats.indexOf(seat), 1)
  }
  selectedSeat.value = null
  renderLayout()
}

function removeArea() {
  const area = findAreaOfSeat(selectedSeat.value) || visibleAreas.value.at(-1)
  if (!area) return
  if (liveSeats(area).length) return proxy.$modal.msgWarning('该区域下仍有台位，请先移除或转移台位')
  const areas = currentFloor.value.areas
  if (area.areaId) area._deleted = true
  else areas.splice(areas.indexOf(area), 1)
  selectedSeat.value = null
  renderLayout()
  proxy.$modal.msgSuccess('区域已移除，保存布局后生效')
}

function moveSeatArea(areaIndex) {
  const seat = selectedSeat.value
  const floor = currentFloor.value
  const oldArea = findAreaOfSeat(seat)
  const newArea = floor.areas[areaIndex]
  if (!oldArea || !newArea || oldArea === newArea) return renderLayout()
  oldArea.seats.splice(oldArea.seats.indexOf(seat), 1)
  newArea.seats ||= []
  newArea.seats.push(seat)
  seat.areaId = newArea.areaId
  seat.areaName = newArea.areaName
  renderLayout()
}

/** 停用需要服务端校验，这里只挡住明显非法的操作并保持开关与数据一致。 */
function seatEnabledChanged(enabled) {
  const seat = selectedSeat.value
  if (!enabled && seat.status === 'OCCUPIED') {
    seat.enabled = true
    return proxy.$modal.msgWarning('该台位正在使用中，请先结束台位再停用')
  }
  if (!enabled && seat.status === 'RESERVED') {
    seat.enabled = true
    return proxy.$modal.msgWarning('该台位存在未核销预约，请先取消预约再停用')
  }
  renderLayout()
}

async function loadBookings(seatId) {
  bookingLoading.value = true
  try {
    const res = await listTableBooking({ pageNum: 1, pageSize: 100, seatId, status: 'RESERVED' })
    const now = Date.now()
    reservedBookings.value = (res.rows || []).filter(item => new Date(item.startTime).getTime() <= now && new Date(item.endTime).getTime() > now)
  } finally {
    bookingLoading.value = false
  }
}

function bookingMemberText(item) { return `${item.memberNickname || '微信用户'}${item.memberNo ? `（${item.memberNo}）` : ''}` }
function groupStatusLabel(status) { return groupStatusLabels[status] || status }

function selectBooking(item) {
  if (openForm.bookingId === item.bookingId) return
  openForm.bookingId = item.bookingId
  inheritBookingMember.value = true
  loadGroupBookings(item.groupNo)
}

let groupRequestSeq = 0
async function loadGroupBookings(groupNo) {
  const seq = ++groupRequestSeq
  groupBookings.value = []
  groupLoading.value = !!groupNo
  if (!groupNo) return
  try {
    const res = await listTableBooking({ pageNum: 1, pageSize: 100, groupNo })
    if (seq === groupRequestSeq) groupBookings.value = res.rows || []
  } finally {
    if (seq === groupRequestSeq) groupLoading.value = false
  }
}

async function handleOpen(bookingId) {
  submitting.value = true
  try {
    const bookingMember = !!bookingId && !!selectedBooking.value?.memberId && !openMember.value
    const inherit = bookingMember && inheritBookingMember.value
    const res = await openTable({ seatId: selectedSeat.value.seatId, bookingId: bookingId || undefined, memberId: openMember.value?.memberId, technicianId: openForm.technicianId || undefined, skipBookingMember: bookingMember && !inherit ? true : undefined, customerName: openForm.customerName || undefined, phone: openForm.phone || undefined, durationMinutes: timedOpening.value ? openForm.durationMinutes || null : null })
    if (inherit && !res.data?.memberId) proxy.$modal.msgWarning('预约已核销并开台。预约会员已停用，本台按散客开台')
    else proxy.$modal.msgSuccess(inherit ? '预约已核销并开台，已关联预约会员' : bookingId ? '预约已核销并开台' : '开台成功')
    drawerVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

function handleClose() {
  settleVisible.value = true
}

async function onSettled() {
  drawerVisible.value = false
  await loadData()
}

function openTransferDialog() {
  if (!transferableSeats.value.length) return proxy.$modal.msgWarning('当前没有可切换的同类型空闲台位')
  transferTargetId.value = null
  transferDialog.value = true
}

async function submitTransfer() {
  if (!transferTargetId.value) return proxy.$modal.msgWarning('请选择目标空闲台位')
  submitting.value = true
  try {
    await transferTableSeat({ fromSeatId: selectedSeat.value.seatId, toSeatId: transferTargetId.value })
    proxy.$modal.msgSuccess('换台成功')
    transferDialog.value = false
    drawerVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

function openTimerDialog() {
  timerForm.timed = !!selectedSeat.value?.plannedEndTime
  timerForm.durationMinutes = 120
  timerDialog.value = true
}

async function submitTimer() {
  if (timerForm.timed && (!timerForm.durationMinutes || timerForm.durationMinutes < 1)) return proxy.$modal.msgWarning('请输入有效的计时分钟数')
  submitting.value = true
  try {
    await updateTableTimer({ seatId: selectedSeat.value.seatId, durationMinutes: timerForm.timed ? timerForm.durationMinutes : null })
    proxy.$modal.msgSuccess('计时已更新')
    timerDialog.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function openVoidDialog() {
  try {
    const { value } = await proxy.$modal.prompt('作废后将释放当前台位且不生成消费单（若为预约核销且未过期会自动恢复预约）。请输入作废原因：', '作废误开台', {
      confirmButtonText: '确定作废',
      cancelButtonText: '取消',
      inputValidator: v => (v && v.trim() ? true : '请填写作废原因')
    })
    submitting.value = true
    await voidTableSession({ seatId: selectedSeat.value.seatId, reason: value.trim() })
    proxy.$modal.msgSuccess('已作废本次开台并释放台位')
    drawerVisible.value = false
    await loadData()
  } catch (e) {
    if (e !== 'cancel' && e !== 'close') throw e
  } finally {
    submitting.value = false
  }
}

function showBookingDialog() {
  Object.assign(bookingForm, { customerName: '', phone: '', timeRange: [] })
  bookingDialog.value = true
  nextTick(() => bookingFormRef.value?.clearValidate())
}

function disablePastDate(date) { return date.getTime() < new Date().setHours(0, 0, 0, 0) }

function submitBooking() {
  bookingFormRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      await addTableBooking({ seatId: selectedSeat.value.seatId, source: 'ADMIN', customerName: bookingForm.customerName, phone: bookingForm.phone, startTime: bookingForm.timeRange[0], endTime: bookingForm.timeRange[1] })
      proxy.$modal.msgSuccess('预约创建成功')
      bookingDialog.value = false
      drawerVisible.value = false
      await loadData()
    } finally {
      submitting.value = false
    }
  })
}

function handleCancelBooking(item) {
  proxy.$modal.confirm(`确定取消 ${item.customerName} 的预约吗？`).then(() => cancelTableBooking(item.bookingId)).then(async () => {
    proxy.$modal.msgSuccess('预约已取消')
    await loadData()
  })
}

onMounted(() => {
  loadData()
  timerInterval = setInterval(updateTimerLabels, 1000)
})
onBeforeUnmount(() => {
  clearInterval(timerInterval)
  cancelAnimationFrame(animationId)
  resizeObserver?.disconnect()
  if (renderer) {
    renderer.domElement.removeEventListener('pointerdown', onPointerDown)
    renderer.domElement.removeEventListener('pointermove', onPointerMove)
    renderer.domElement.removeEventListener('pointerup', onPointerUp)
    renderer.domElement.removeEventListener('pointercancel', onPointerUp)
    if (mapGroup) disposeObject(mapGroup)
    if (ground) disposeObject(ground)
    seatTextures.forEach(texture => texture.dispose())
    seatTextures.clear()
    renderer.dispose()
    renderer.forceContextLoss()
    renderer.domElement.remove()
  }
  scene = camera = renderer = mapGroup = ground = null
})
</script>

<style scoped lang="scss">
.table-page { min-height: calc(100vh - 84px); background: #f1f5f9; }
.page-head { display: flex; align-items: center; justify-content: space-between; gap: 18px; margin-bottom: 16px; }
.page-head h2 { margin: 0 0 5px; color: #0f172a; font-size: 24px; }
.page-head p { margin: 0; color: #64748b; font-size: 13px; }
.head-actions { display: flex; flex-wrap: wrap; justify-content: flex-end; }
.workspace { display: grid; grid-template-columns: minmax(0, 1fr); gap: 16px; }
.workspace.editing { grid-template-columns: minmax(0, 1fr) 300px; }
.map-card, .edit-panel { background: #fff; border: 1px solid #e2e8f0; border-radius: 14px; box-shadow: 0 8px 28px rgba(15, 23, 42, .06); overflow: hidden; }
.map-toolbar { min-height: 58px; padding: 0 18px; display: flex; align-items: center; justify-content: space-between; gap: 16px; border-bottom: 1px solid #e2e8f0; }
.floor-tabs { min-width: 180px; --el-text-color-primary: #334155; }
.floor-tabs :deep(.el-tabs__header) { margin: 0; }
.floor-tabs :deep(.el-tabs__nav-wrap::after) { display: none; }
.legend { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 16px; color: #475569; font-size: 13px; }
.legend span { display: inline-flex; align-items: center; gap: 6px; }
.legend i { width: 10px; height: 10px; border-radius: 50%; }
.scene { position: relative; height: calc(100vh - 238px); min-height: 480px; overflow: hidden; touch-action: none; }
.scene.draggable { cursor: grab; }
.scene.draggable:active { cursor: grabbing; }
.scene :deep(canvas) { display: block; width: 100%; height: 100%; }
.empty-map { position: absolute; z-index: 2; inset: 0; display: grid; place-items: center; color: #94a3b8; pointer-events: none; }
.edit-tip { position: absolute; z-index: 2; top: 14px; left: 50%; transform: translateX(-50%); padding: 7px 13px; color: #1d4ed8; background: rgba(239, 246, 255, .94); border: 1px solid #bfdbfe; border-radius: 20px; font-size: 12px; pointer-events: none; }
.edit-panel { padding: 18px; overflow-y: auto; max-height: calc(100vh - 164px); }
.panel-title { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; color: #0f172a; font-size: 17px; }
.panel-status { display: inline-flex; align-items: center; gap: 6px; margin-left: 12px; color: #64748b; font-size: 13px; }
.panel-status i { width: 10px; height: 10px; border-radius: 50%; }
.remove-button { margin-top: 16px; }
.edit-panel :deep(.el-input-number) { width: 100%; }
.edit-panel :deep(.el-form-item__label) { color: #475569; }
.seat-summary { display: grid; grid-template-columns: 14px auto 1fr; align-items: center; gap: 8px; margin-bottom: 24px; padding: 14px; background: #f8fafc; border-radius: 10px; color: #64748b; }
.seat-summary strong { color: #0f172a; }
.seat-summary span:last-child { text-align: right; font-size: 12px; }
.status-dot { width: 11px; height: 11px; border-radius: 50%; }
.full-button { width: 100%; }
.close-button { margin-top: 20px; }
.timer-summary { margin-bottom: 16px; padding: 16px; background: #f0f8f3; color: #568774; border-radius: 10px; font-size: 22px; font-variant-numeric: tabular-nums; text-align: center; }
.timer-summary.expired { background: #fef2f2; color: #dc2626; }
.booking-list { min-height: 100px; margin-bottom: 18px; }
.booking-item { position: relative; padding: 12px; margin-bottom: 10px; border: 1px solid #e2e8f0; border-radius: 9px; cursor: pointer; transition: .2s; }
.booking-item:hover, .booking-item.selected { border-color: #409eff; background: #eff6ff; }
.booking-item:hover strong, .booking-item.selected strong { color: #0f172a; }
.booking-item div { display: flex; gap: 12px; align-items: center; }
.booking-item span, .booking-item small { color: #64748b; }
.booking-item small { display: block; margin-top: 7px; }
.booking-item .el-button { position: absolute; right: 8px; top: 5px; }
.booking-group, .booking-member { margin-bottom: 18px; padding: 10px 12px; background: #f8fafc; border-radius: 9px; color: #64748b; font-size: 13px; }
.booking-group { min-height: 42px; }
.booking-group strong { color: #0f172a; }
.booking-group p { display: flex; justify-content: space-between; align-items: center; margin: 7px 0 0; }
.booking-group .el-tag { margin-left: 6px; }
.booking-member { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 0 12px; }
.booking-member .el-checkbox { --el-checkbox-text-color: #475569; --el-checkbox-bg-color: #fff; --el-checkbox-input-border: 1px solid #cbd5e1; }
.occupied-ops { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-top: 12px; }
.occupied-ops .el-button { margin-left: 0; }
.quick-mins { display: flex; gap: 8px; margin-top: 8px; width: 100%; }
@media (max-width: 900px) {
  .workspace.editing { grid-template-columns: 1fr; }
  .edit-panel { max-height: none; }
  .scene { height: 58vh; min-height: 400px; }
}
@media (max-width: 640px) {
  .table-page { padding: 12px; }
  .page-head, .map-toolbar { align-items: flex-start; flex-direction: column; }
  .head-actions { justify-content: flex-start; }
  .map-toolbar { padding: 8px 12px 12px; }
  .legend { justify-content: flex-start; gap: 8px 12px; }
  .scene { min-height: 360px; height: 56vh; }
  :deep(.el-drawer) { width: 92% !important; }
}
</style>
