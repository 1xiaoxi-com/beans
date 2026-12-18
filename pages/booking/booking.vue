<template>
	<view class="page">
		<!-- 步骤 0：选择预约项目（PRD 7.10） -->
		<view class="pick" v-if="!bizType">
			<view class="pick-head">
				<text class="pick-title">选择预约项目</text>
				<text class="pick-sub">不收定金，到店后按所选项目消费</text>
			</view>

			<view class="biz-card" hover-class="biz-card-hover" @tap="pickBiz('BEAD')">
				<image class="biz-icon" src="/static/img/booking-bead.jpg" mode="aspectFill"></image>
				<view class="biz-main">
					<view class="biz-line">
						<text class="biz-name">拼豆</text>
						<text class="biz-tag ok">即时确认</text>
					</view>
					<text class="biz-desc">选日期、时段和人数，系统自动分配台位</text>
					<text v-if="loaded" class="biz-hint" :class="{ none: !beadOpenSlots }">{{ beadHint }}</text>
				</view>
				<uni-icons type="right" size="16" color="#c8c9cc"></uni-icons>
			</view>

			<view class="biz-card" hover-class="biz-card-hover" @tap="pickBiz('NAIL')">
				<image class="biz-icon" src="/static/img/booking-nail.jpg" mode="aspectFill"></image>
				<view class="biz-main">
					<view class="biz-line">
						<text class="biz-name">美甲</text>
						<text class="biz-tag">可选美甲师</text>
					</view>
					<text class="biz-desc">选日期、时段、意向款式及美甲师，门店确认后到店即做</text>
				</view>
				<uni-icons type="right" size="16" color="#c8c9cc"></uni-icons>
			</view>

			<view class="tips">
				<text v-if="loaded" class="tips-item">· 可以预约{{ rangeText }}的时段</text>
				<text class="tips-item">· 预约开始前可以在本页取消</text>
			</view>
		</view>

		<template v-else>
			<view class="biz-bar">
				<text class="biz-bar-name">{{ bizType === 'NAIL' ? '美甲预约' : '拼豆预约' }}</text>
				<text class="biz-bar-reset" @tap="resetBiz">重选项目</text>
			</view>

			<!-- 日期 -->
			<view class="block">
				<view class="block-head">
					<text class="block-step">1</text>
					<text class="block-title">选择日期</text>
				</view>
				<scroll-view class="day-row" scroll-x>
					<view v-for="d in days" :key="d.date" class="day" :class="{ on: date === d.date }" @tap="changeDay(d.date)">
						<text class="day-week">{{ d.label }}</text>
						<text class="day-num">{{ d.short }}</text>
					</view>
				</scroll-view>
			</view>

			<!-- 时段 -->
			<view class="block">
				<view class="block-head">
					<text class="block-step">2</text>
					<text class="block-title">选择时段</text>
					<text class="block-tip">{{ bizType === 'BEAD' ? '显示剩余台位' : '显示每时段剩余美甲名额' }}</text>
				</view>
				<view class="slot-grid">
					<view v-for="s in slots" :key="s.slot" class="slot" :class="{ on: slot === s.slot, disabled: slotDisabled(s) }" @tap="pickSlot(s)">
						<text class="slot-time">{{ s.slot }}</text>
						<text v-if="slotDisabled(s)" class="slot-left full">{{ s.past ? '已过' : '已约满' }}</text>
						<text v-else-if="bizType === 'BEAD'" class="slot-left">余 {{ s.beadLeft }} 位</text>
						<text v-else class="slot-left">余 {{ s.nailLeft }} 位</text>
					</view>
				</view>
			</view>

			<!-- 美甲：意向项目 / 美甲师 / 备注 -->
			<view class="block" v-if="bizType === 'NAIL'">
				<view class="block-head">
					<text class="block-step">3</text>
					<text class="block-title">款式与美甲师</text>
					<text class="block-tip">选填，也可到店决定</text>
				</view>
				<view v-if="nailPackages.length" class="nail-group">
					<text class="nail-label">意向美甲项目</text>
					<view class="chip-wrap">
						<text class="chip" :class="{ on: !selectedPackageId }" @tap="selectedPackageId = null">到店选款式</text>
						<text v-for="p in nailPackages" :key="p.id" class="chip" :class="{ on: selectedPackageId === p.id }" @tap="selectedPackageId = p.id">{{ p.name }} ¥{{ p.storedPrice }}</text>
					</view>
				</view>
				<view v-if="technicians.length" class="nail-group">
					<text class="nail-label">选择美甲师</text>
					<view class="tech-list">
						<view class="tech-card" :class="{ on: !selectedTechId }" @tap="selectedTechId = null">
							<text class="tech-name">到店安排</text>
							<text class="tech-sub">不指定美甲师</text>
						</view>
						<view v-for="t in technicians" :key="t.id" class="tech-card" :class="{ on: selectedTechId === t.id, off: isTechBusy(t.id) }" @tap="pickTech(t)">
							<view class="tech-top">
								<image v-if="t.avatar" class="tech-avatar" :src="resolveUrl(t.avatar)" mode="aspectFill"></image>
								<view class="tech-info">
									<text class="tech-name">{{ t.name }}<text v-if="t.title" class="tech-title"> · {{ t.title }}</text></text>
									<text class="tech-sub">{{ isTechBusy(t.id) ? '该时段已被预约' : (t.specialty || '在岗可约') }}</text>
								</view>
							</view>
						</view>
					</view>
				</view>
				<view class="nail-group">
					<text class="nail-label">款式 / 颜色备注（选填）</text>
					<input class="remark-input" v-model="remark" maxlength="200" placeholder="如：想做纯欲猫眼短甲 / 需卸甲 / 自带图" />
				</view>
			</view>

			<!-- 人数（仅拼豆） -->
			<view class="block" v-if="bizType === 'BEAD'">
				<view class="block-head">
					<text class="block-step">3</text>
					<text class="block-title">到店人数</text>
					<text class="block-tip">一台一人，按人数分配台位</text>
				</view>
				<view class="stepper">
					<view class="step-btn" :class="{ off: people <= 1 }" @tap="setPeople(people - 1)">－</view>
					<text class="step-num">{{ people }}</text>
					<view class="step-btn" :class="{ off: people >= maxPeople }" @tap="setPeople(people + 1)">＋</view>
					<text class="step-tip">最多 {{ maxPeople }} 人</text>
				</view>
			</view>

			<view class="footer-space"></view>

			<view class="footer">
				<view class="footer-info">
					<text class="footer-price">{{ bizType === 'BEAD' ? people + ' 人' : '意向预约' }}</text>
					<text class="footer-tip">{{ summaryText }}</text>
				</view>
				<button class="footer-btn" :disabled="!canSubmit || submitting" :loading="submitting" @tap="submit">{{ submitText }}</button>
			</view>

			<!-- 成功提示：不需要核销码，到店报会员号 / 手机号即可 -->
			<view class="modal" v-if="order" @tap="closeOrder">
				<view class="modal-mask"></view>
				<view class="modal-card" @tap.stop>
					<view class="modal-head">
						<text class="modal-title">{{ order.status === 'INTENT' ? '已提交，等待门店确认' : '预约成功' }}</text>
						<text class="modal-close" @tap="closeOrder">×</text>
					</view>
					<view class="modal-summary">
						<view class="row"><text class="k">项目</text><text class="v">{{ order.bizType === 'NAIL' ? '美甲' : '拼豆' }}</text></view>
						<view class="row"><text class="k">日期</text><text class="v">{{ dateLabel }}</text></view>
						<view class="row"><text class="k">时段</text><text class="v">{{ order.slot }}</text></view>
						<view class="row" v-if="order.bizType === 'BEAD'"><text class="k">台位</text><text class="v">{{ (order.seats || []).join('、') }}</text></view>
						<view class="row" v-if="order.bizType === 'BEAD'"><text class="k">人数</text><text class="v">{{ people }} 人</text></view>
						<view class="row" v-if="order.bizType === 'NAIL'"><text class="k">意向项目</text><text class="v">{{ order.serviceName || '到店选款式' }}</text></view>
						<view class="row" v-if="order.bizType === 'NAIL'"><text class="k">美甲师</text><text class="v">{{ order.technicianName || '到店安排' }}</text></view>
						<view class="row" v-if="order.remark"><text class="k">备注</text><text class="v">{{ order.remark }}</text></view>
					</view>
					<text class="modal-hold">{{ order.status === 'INTENT' ? '门店会在营业时间内电话联系你确认，请留意来电' : '到店后报会员号或手机号即可，无需核销码' }}</text>
					<button class="modal-btn" @tap="closeOrder">我知道了</button>
				</view>
			</view>
		</template>

		<!-- 待到店的预约：开始前可取消整组 -->
		<view class="block" v-if="myBookings.length">
			<view class="block-head">
				<view class="block-bead"></view>
				<text class="block-title">我的预约</text>
				<text class="block-tip">开始前可取消</text>
			</view>
			<view v-for="(b, i) in myBookings" :key="b.groupNo || i" class="booked">
				<view class="booked-info">
					<text class="booked-title">{{ b.bizType === 'NAIL' ? '美甲' : '拼豆' }} · {{ bookingTime(b) }}</text>
					<text class="booked-desc">{{ bookingDesc(b) }}</text>
				</view>
				<text v-if="b.cancellable" class="booked-cancel" @tap="cancelMine(b)">取消预约</text>
			</view>
		</view>
	</view>
</template>

<script>
	import { getOptions, submitBooking, listMyBookings, cancelBooking } from '@/api/booking.js'
	import { resolveUrl } from '@/utils/request.js'
	import { authState } from '@/utils/auth.js'
	import { requirePhone } from '@/utils/phone.js'

	const OPEN_STATUS = ['RESERVED', 'INTENT', 'CONFIRMED']
	// 后端时间是「yyyy-MM-dd HH:mm:ss」，iOS 的 Date 不认带横线的写法
	const toTime = (text) => new Date(String(text).replace(/-/g, '/')).getTime()

	// 到店预约（PRD 7.10）：拼豆按人数分配台位，美甲只登记意向由门店电话确认；本期不收定金
	export default {
		data() {
			return {
				bizType: '',
				days: [],
				date: '',
				slots: [],
				slot: '',
				people: 1,
				maxPeople: 4,
				nailPackages: [],
				technicians: [],
				selectedPackageId: null,
				selectedTechId: null,
				remark: '',
				order: null,
				submitting: false,
				loaded: false,
				myBookings: []
			}
		},
		computed: {
			member() { return authState.member || {} },
			slotItem() { return this.slots.find(s => s.slot === this.slot) },
			canSubmit() {
				if (!this.slot || !this.slotItem) return false
				if (this.bizType === 'BEAD') return this.slotItem.beadLeft >= this.people
				return !this.slotItem.past && (this.slotItem.nailLeft > 0)
			},
			// 按钮点不了时说明原因：没选时段，或拼豆人数超过了所选时段剩余的台位
			submitText() {
				if (this.canSubmit) return '提交预约'
				if (this.bizType === 'BEAD' && this.slotItem && this.slotItem.beadLeft > 0) return `只剩 ${this.slotItem.beadLeft} 位`
				return '请选择时段'
			},
			dateLabel() {
				const d = this.days.find(x => x.date === this.date)
				return d ? `${d.label} ${d.short}` : this.date
			},
			summaryText() {
				if (!this.slot) return '请选择时段'
				return `${this.dateLabel} ${this.slot}`
			},
			// 当前日期（进入页面时是今天）还能约拼豆的时段数
			beadOpenSlots() { return this.slots.filter(s => !s.past && s.beadLeft > 0).length },
			beadHint() {
				const d = this.days.find(x => x.date === this.date)
				const day = d ? d.label : '当天'
				if (this.beadOpenSlots) return `${day}还有 ${this.beadOpenSlots} 个时段可约`
				return this.slots.every(s => s.past) ? `${day}的时段已结束，可以预约其他日期` : `${day}已约满，可以预约其他日期`
			},
			rangeText() { return this.days.length > 1 ? `今天起 ${this.days.length} 天内` : '今天' }
		},
		onShow() {
			if (!this.loaded) this.load()
			this.loadMine()
		},
		methods: {
			pickBiz(t) {
				if (!requirePhone('预约')) return
				this.bizType = t
				this.slot = ''
				this.people = 1
				this.selectedPackageId = null
				this.selectedTechId = null
				this.remark = ''
			},
			resolveUrl,
			isTechBusy(techId) {
				if (!this.slotItem || !this.slotItem.bookedTechnicianIds) return false
				return this.slotItem.bookedTechnicianIds.includes(techId)
			},
			pickTech(t) {
				if (this.isTechBusy(t.id)) return uni.showToast({ title: '该美甲师在该时段已被预约', icon: 'none' })
				this.selectedTechId = t.id
			},
			resetBiz() {
				this.bizType = ''
				this.slot = ''
			},
			async load(date) {
				try {
					const res = await getOptions(date)
					this.days = res.days
					this.date = res.date
					this.slots = res.slots
					this.maxPeople = res.maxPeople || 4
					this.nailPackages = res.nailPackages || []
					this.technicians = res.technicians || []
					this.loaded = true
					// 重新加载后原来的时段可能不再可选
					if (this.slot && !this.slots.some(s => s.slot === this.slot && !this.slotDisabled(s))) this.slot = ''
				} catch (e) {}
			},
			changeDay(date) {
				this.date = date
				this.slot = ''
				this.load(date)
			},
			slotDisabled(s) { return this.bizType === 'BEAD' ? s.past || s.beadLeft <= 0 : s.past || s.nailLeft <= 0 },
			pickSlot(s) {
				if (this.slotDisabled(s)) return
				this.slot = s.slot
				if (this.bizType === 'BEAD' && s.beadLeft < this.people) this.people = s.beadLeft
				if (this.bizType === 'NAIL' && this.selectedTechId && (s.bookedTechnicianIds || []).includes(this.selectedTechId)) {
					this.selectedTechId = null
				}
			},
			setPeople(n) {
				if (n < 1 || n > this.maxPeople) return
				this.people = n
			},
			async submit() {
				if (!this.canSubmit || this.submitting) return
				if (!requirePhone('预约')) return
				this.submitting = true
				try {
					const payload = { bizType: this.bizType, date: this.date, slot: this.slot, people: this.people }
					if (this.bizType === 'NAIL') {
						if (this.selectedPackageId) payload.packageId = String(this.selectedPackageId)
						if (this.selectedTechId) payload.technicianId = String(this.selectedTechId)
						if (this.remark.trim()) payload.remark = this.remark.trim()
					}
					const res = await submitBooking(payload)
					this.order = Object.assign({}, res, { slot: this.slot })
					this.loadMine()
				} catch (e) {} finally {
					this.submitting = false
				}
			},
			closeOrder() {
				this.order = null
				this.slot = ''
				this.resubscribe()
			},
			// 预约成功后刷新剩余台位，避免显示过期数字
			resubscribe() { this.load(this.date) },
			// 只列出还没到店、时段没结束的预约，和后端「待到店预约上限」的口径一致
			async loadMine() {
				try {
					const list = await listMyBookings(false)
					const now = Date.now()
					this.myBookings = (list || []).filter(b => OPEN_STATUS.includes(b.status) && toTime(b.endTime) > now).reverse()
				} catch (e) {}
			},
			bookingTime(b) {
				return `${b.startTime.slice(5, 10).replace('-', '/')} ${b.startTime.slice(11, 16)}-${b.endTime.slice(11, 16)}`
			},
			bookingDesc(b) {
				if (b.bizType === 'NAIL') {
					const parts = [b.status === 'CONFIRMED' ? '门店已确认' : '等待门店确认']
					if (b.serviceName) parts.push(b.serviceName)
					if (b.technicianName) parts.push(`美甲师：${b.technicianName}`)
					if (b.remark) parts.push(`备注：${b.remark}`)
					return parts.join(' · ')
				}
				const seats = b.seats || []
				return `${seats.length} 人 · 台位 ${seats.join('、')}`
			},
			cancelMine(b) {
				uni.showModal({
					title: '取消预约',
					content: `确定取消 ${this.bookingTime(b)} 的${b.bizType === 'NAIL' ? '美甲' : '拼豆'}预约吗？`,
					confirmText: '取消预约',
					confirmColor: '#FF3B30',
					success: async (res) => {
						if (!res.confirm) return
						try {
							await cancelBooking(b.groupNo)
							uni.showToast({ title: '预约已取消', icon: 'none' })
							this.loadMine()
							this.load(this.date)
						} catch (e) {}
					}
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { min-height: 100vh; padding: 0 24rpx 160rpx; background: $c-page; box-sizing: border-box; }

	.block {
		margin-top: 24rpx;
		padding: 28rpx;
		@include card;

		&-head { display: flex; align-items: center; gap: 12rpx; }
		&-step {
			width: 40rpx; height: 40rpx; line-height: 40rpx;
			text-align: center;
			color: #fff; font-size: 22rpx; font-weight: 700;
			background: $grad-primary;
			border-radius: 50%;
		}
		&-bead { @include bead; }
		&-title { font-size: 30rpx; color: $c-title; font-weight: 700; }
		&-tip { font-size: 22rpx; color: $c-sub; margin-left: auto; }
	}

	.pick-head { padding: 40rpx 8rpx 4rpx; display: flex; flex-direction: column; gap: 10rpx; }
	.pick-title { font-size: 44rpx; font-weight: 700; color: $c-title; }
	.pick-sub { font-size: 24rpx; color: $c-sub; }

	.biz-card {
		margin-top: 24rpx;
		padding: 32rpx 28rpx;
		display: flex;
		align-items: center;
		gap: 24rpx;
		@include card;
	}
	.biz-card-hover { background: #F3F8FF; }
	.biz-icon { flex-shrink: 0; width: 128rpx; height: 128rpx; background: $c-primary-soft; border-radius: 32rpx; }
	.biz-main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 10rpx; }
	.biz-line { display: flex; align-items: center; gap: 14rpx; }
	.biz-name { font-size: 36rpx; font-weight: 700; color: $c-title; }
	.biz-tag {
		padding: 2rpx 14rpx;
		font-size: 20rpx; color: $c-primary;
		background: $c-primary-soft; border-radius: 12rpx;

		&.ok { color: $c-success; background: #E9FBEF; }
	}
	.biz-desc { font-size: 24rpx; color: $c-text; line-height: 34rpx; }
	.biz-hint {
		font-size: 22rpx; color: $c-primary;

		&.none { color: $c-sub; }
	}

	.tips { margin-top: 28rpx; padding: 0 8rpx; display: flex; flex-direction: column; gap: 8rpx; }
	.tips-item { font-size: 22rpx; color: $c-sub; line-height: 32rpx; }

	.biz-bar {
		margin-top: 24rpx;
		padding: 22rpx 28rpx;
		background: $c-primary-soft;
		border-radius: 24rpx;
		display: flex;
		align-items: center;
		justify-content: space-between;

		&-name { font-size: 30rpx; color: $c-primary; font-weight: 700; }
		&-reset { font-size: 24rpx; color: $c-primary; }
	}

	.day-row { margin-top: 24rpx; white-space: nowrap; }
	.day {
		display: inline-flex;
		flex-direction: column;
		align-items: center;
		width: 120rpx;
		margin-right: 16rpx;
		padding: 18rpx 0;
		background: $c-fill;
		border-radius: 20rpx;

		&-week { font-size: 22rpx; color: $c-text; }
		&-num { margin-top: 6rpx; font-size: 28rpx; color: $c-title; font-weight: 700; }
		&.on { background: $grad-primary; }
		&.on &-week, &.on &-num { color: #fff; }
	}

	// 每行三个时段：卡片内宽 646rpx，减去两个 16rpx 的间距后每个 204rpx
	.slot-grid { margin-top: 24rpx; display: flex; flex-wrap: wrap; gap: 16rpx; }
	.slot {
		width: 204rpx;
		padding: 20rpx 0;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 6rpx;
		background: $c-fill;
		border: 2rpx solid transparent;
		border-radius: 20rpx;
		box-sizing: border-box;

		&-time { font-size: 26rpx; color: $c-title; }
		&-left { font-size: 20rpx; color: $c-success; }
		&-left.full { color: $c-faint; }
		&.on { background: $c-primary-soft; border-color: $c-primary; }
		&.on &-time { color: $c-primary; font-weight: 700; }
		&.disabled { opacity: .5; }
	}

	.stepper { margin-top: 24rpx; display: flex; align-items: center; gap: 24rpx; }
	.step-btn {
		width: 68rpx; height: 68rpx; line-height: 64rpx;
		text-align: center; font-size: 36rpx; color: $c-primary;
		background: $c-primary-soft; border-radius: 50%;
	}
	.step-btn.off { color: $c-faint; background: $c-fill; }
	.step-num { min-width: 48rpx; text-align: center; font-size: 36rpx; font-weight: 700; color: $c-title; }
	.step-tip { font-size: 22rpx; color: $c-sub; }

	.nail-group { margin-top: 24rpx; }
	.nail-label { display: block; margin-bottom: 14rpx; font-size: 24rpx; font-weight: 600; color: $c-text; }
	.chip-wrap { display: flex; flex-wrap: wrap; gap: 14rpx; }
	.chip { padding: 12rpx 24rpx; font-size: 24rpx; color: $c-text; background: $c-fill; border: 2rpx solid transparent; border-radius: 28rpx; }
	.chip.on { color: $c-primary; font-weight: 600; background: $c-primary-soft; border-color: $c-primary; }
	.tech-list { display: flex; flex-wrap: wrap; gap: 14rpx; }
	.tech-card { width: calc(50% - 7rpx); padding: 18rpx 20rpx; box-sizing: border-box; background: $c-fill; border: 2rpx solid transparent; border-radius: 20rpx; display: flex; flex-direction: column; gap: 6rpx; }
	.tech-card.on { background: $c-primary-soft; border-color: $c-primary; }
	.tech-card.off { opacity: .48; }
	.tech-top { display: flex; align-items: center; gap: 14rpx; }
	.tech-avatar { flex-shrink: 0; width: 64rpx; height: 64rpx; border-radius: 50%; background: #E5ECF5; }
	.tech-info { min-width: 0; display: flex; flex-direction: column; gap: 4rpx; }
	.tech-name { font-size: 26rpx; font-weight: 600; color: $c-title; }
	.tech-title { font-size: 20rpx; font-weight: 400; color: $c-sub; }
	.tech-sub { font-size: 20rpx; color: $c-sub; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
	.remark-input { height: 80rpx; padding: 0 22rpx; font-size: 26rpx; color: $c-title; background: $c-fill; border-radius: 18rpx; }

	.footer-space { height: 40rpx; }
	.footer {
		position: fixed; left: 0; right: 0; bottom: 0;
		padding: 20rpx 32rpx calc(20rpx + env(safe-area-inset-bottom));
		display: flex; align-items: center; justify-content: space-between;
		background: #fff; box-shadow: 0 -6rpx 24rpx rgba(31, 78, 150, .08);
	}
	.footer-info { display: flex; flex-direction: column; gap: 6rpx; }
	.footer-price { font-size: 34rpx; font-weight: 700; color: $c-title; }
	.footer-tip { font-size: 22rpx; color: $c-sub; }
	.footer-btn {
		@include btn-reset;
		width: 280rpx; height: 88rpx; line-height: 88rpx;
		font-size: 28rpx; font-weight: 600;
		border-radius: 44rpx;
		@include btn-primary;

		&::after { border: none; }
	}
	.footer-btn[disabled] { color: #fff; background: #C9D3E0; box-shadow: none; }

	.booked {
		margin-top: 20rpx;
		padding: 22rpx 24rpx;
		display: flex; align-items: center; justify-content: space-between; gap: 20rpx;
		background: $c-fill;
		border-radius: 20rpx;

		&-info { display: flex; flex-direction: column; gap: 8rpx; min-width: 0; }
		&-title { font-size: 26rpx; color: $c-title; font-weight: 600; }
		&-desc { font-size: 22rpx; color: $c-sub; }
		&-cancel { flex-shrink: 0; padding: 12rpx 24rpx; font-size: 24rpx; color: $c-text; background: #fff; border-radius: 28rpx; }
	}

	.modal { position: fixed; top: 0; right: 0; bottom: 0; left: 0; z-index: 99; display: flex; align-items: center; justify-content: center; }
	.modal-mask { position: absolute; top: 0; right: 0; bottom: 0; left: 0; background: rgba(0, 0, 0, .45); }
	.modal-card { position: relative; width: 600rpx; background: #fff; border-radius: 32rpx; overflow: hidden; }
	.modal-head { padding: 36rpx 32rpx 0; display: flex; align-items: center; justify-content: space-between; }
	.modal-title { font-size: 34rpx; font-weight: 700; color: $c-title; }
	.modal-close { font-size: 40rpx; color: $c-faint; line-height: 1; }
	.modal-summary { margin: 24rpx 32rpx 0; padding: 12rpx 24rpx; background: $c-fill; border-radius: 20rpx; }
	.modal-hold { display: block; padding: 20rpx 32rpx 8rpx; font-size: 22rpx; color: $c-sub; line-height: 32rpx; }
	.modal-btn {
		@include btn-reset;
		margin: 24rpx 32rpx 36rpx;
		height: 88rpx; line-height: 88rpx;
		font-size: 28rpx; font-weight: 600;
		border-radius: 44rpx;
		@include btn-primary;

		&::after { border: none; }
	}

	.row { display: flex; justify-content: space-between; padding: 12rpx 0; font-size: 26rpx; }
	.k { color: $c-sub; }
	.v { color: $c-title; }
</style>
