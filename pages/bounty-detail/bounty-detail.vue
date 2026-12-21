<template>
	<view class="page" v-if="b">
		<swiper class="gallery" :indicator-dots="b.images.length > 1" circular>
			<swiper-item v-for="img in b.images" :key="img"><image class="gallery-img" :src="resolveUrl(img)" mode="aspectFit" @tap="preview(b.images, img)"></image></swiper-item>
		</swiper>

		<view class="card">
			<view class="head">
				<text class="title">{{ b.title }}</text>
				<text class="status" :class="b.status">{{ STATUS[b.status] }}</text>
			</view>
			<view class="reward-row">
				<text class="reward">{{ b.reward }}<text class="unit"> 积分</text></text>
				<text v-if="Number(b.serviceRate)" class="sub">平台服务费 {{ Number(b.serviceRate) }}%</text>
			</view>
			<view class="info">
				<view class="info-row"><text>难度</text><text>{{ DIFFICULTY[b.difficulty] }}</text></view>
				<view class="info-row"><text>豆子规格</text><text>{{ b.beadSize }}</text></view>
				<view class="info-row"><text>成品形式</text><text>{{ b.productForm }}{{ b.finishedSize ? ' · ' + b.finishedSize : '' }}</text></view>
				<view class="info-row"><text>材料</text><text>{{ b.materialMode === 'PUBLISHER' ? '发布人提供（到店寄存）' : '接单人自备' }}</text></view>
				<view class="info-row"><text>接单方式</text><text>{{ b.takeMode === 'FIRST' ? '先到先得' : '发布人选定' }}</text></view>
				<view class="info-row"><text>截止时间</text><text>{{ b.deadline }}</text></view>
			</view>
			<text class="section">制作要求</text>
			<text class="requirement">{{ b.requirement }}</text>
			<view class="publisher">
				<image v-if="b.publisherAvatar" class="avatar" :src="resolveUrl(b.publisherAvatar)" mode="aspectFill"></image>
				<view v-else class="avatar avatar-empty"></view>
				<text class="name">{{ b.publisherNickname }}</text>
				<text v-if="b.publisherTitle" class="badge" :style="{ color: b.publisherTitleColor, borderColor: b.publisherTitleColor }">{{ b.publisherTitle }}</text>
				<text class="sub right">发布于 {{ b.createTime }}</text>
			</view>
		</view>

		<!-- 状态提示 -->
		<view v-if="notice" class="notice" :class="notice.type">{{ notice.text }}</view>

		<!-- 发布人：申请列表与选定接单人 -->
		<view v-if="role === 'PUBLISHER' && applies.length" class="card">
			<text class="section">接单申请（{{ applies.length }}）</text>
			<view v-for="a in applies" :key="a.memberId" class="apply">
				<image v-if="a.avatar" class="avatar" :src="resolveUrl(a.avatar)" mode="aspectFill"></image>
				<view v-else class="avatar avatar-empty"></view>
				<view class="apply-info">
					<view class="apply-name">
						<text>{{ a.nickname }}</text>
						<text v-if="a.title" class="badge" :style="{ color: a.titleColor, borderColor: a.titleColor }">{{ a.title }}</text>
					</view>
					<text class="sub">信用分 {{ a.creditScore }} · 已完成 {{ a.doneCount }} 单</text>
					<text v-if="a.note" class="sub">「{{ a.note }}」</text>
				</view>
				<button v-if="b.status === 'OPEN' && a.status === 'APPLIED'" class="mini" @tap="select(a)">选TA</button>
				<text v-else class="sub">{{ APPLY_STATUS[a.status] }}</text>
			</view>
		</view>

		<!-- 制作进度（发布人、接单人可见，不可修改） -->
		<view v-if="progress.length" class="card">
			<text class="section">制作进度</text>
			<view v-for="p in progress" :key="p.progressId" class="progress">
				<view class="progress-head"><text class="percent">{{ p.percent }}%</text><text class="sub">{{ p.createTime }}</text></view>
				<text v-if="p.note" class="progress-note">{{ p.note }}</text>
				<view class="thumbs"><image v-for="img in split(p.images)" :key="img" class="thumb" :src="resolveUrl(img)" mode="aspectFill" @tap="preview(split(p.images), img)"></image></view>
			</view>
		</view>

		<!-- 寄存照片：发布人可先线上查看再确认（PRD 7.7.5 第 3 条） -->
		<view v-if="productPhotos.length" class="card">
			<text class="section">寄存成品照片</text>
			<view class="thumbs"><image v-for="img in productPhotos" :key="img" class="thumb big" :src="resolveUrl(img)" mode="aspectFill" @tap="preview(productPhotos, img)"></image></view>
		</view>

		<!-- 双方站内留言板（仅发布人和接单人可见，禁止留联系方式） -->
		<view v-if="showComments" class="card">
			<view class="comment-head">
				<text class="section">双方沟通留言（{{ comments.length }}）</text>
				<text v-if="canComment" class="comment-add" @tap="openComment">发留言</text>
			</view>
			<text class="sub">仅发布人与接单人可见，用于确认色号、尺寸和细节，请勿发送联系方式</text>
			<view v-if="!comments.length" class="comment-empty">暂无留言，点击右上角可向对方发消息</view>
			<view v-for="c in comments" :key="c.commentId" class="comment-item" :class="{ mine: c.role === role }">
				<view class="comment-meta">
					<text class="comment-role">{{ c.role === 'PUBLISHER' ? '发布人' : '接单人' }} · {{ c.memberNickname || '微信用户' }}</text>
					<text class="sub">{{ c.createTime }}</text>
				</view>
				<text class="comment-body">{{ c.content }}</text>
				<view v-if="split(c.images).length" class="thumbs">
					<image v-for="img in split(c.images)" :key="img" class="thumb" :src="resolveUrl(img)" mode="aspectFill" @tap="preview(split(c.images), img)"></image>
				</view>
			</view>
		</view>

		<!-- 申诉 -->
		<view v-if="appeals.length" class="card">
			<text class="section">申诉</text>
			<view v-for="a in appeals" :key="a.appealId" class="appeal">
				<text class="sub">{{ a.status === 'OPEN' ? '门店处理中' : '已仲裁' }} · {{ a.createTime }}</text>
				<view v-for="e in a.evidences" :key="e.evidenceId" class="evidence">
					<text>{{ e.role === 'PUBLISHER' ? '发布人' : '接单人' }}：{{ e.content }}</text>
					<view class="thumbs"><image v-for="img in split(e.images)" :key="img" class="thumb" :src="resolveUrl(img)" mode="aspectFill" @tap="preview(split(e.images), img)"></image></view>
				</view>
				<text v-if="a.status === 'RULED'" class="ruling">仲裁结果：{{ RESULT[a.result] }}{{ a.result === 'SPLIT' ? `，接单人 ${a.takerPoints} 积分` : '' }}{{ a.newDeadline ? `，新截止时间 ${a.newDeadline}` : '' }}。{{ a.rulingReason }}</text>
			</view>
		</view>

		<!-- 悬赏客服帮助入口 -->
		<view class="cs-card">
			<text class="cs-text">对悬赏规则、寄存或验收有疑问？</text>
			<button class="cs-btn" open-type="contact">联系门店客服</button>
		</view>

		<view class="footer-space"></view>

		<!-- 操作栏：按身份和状态显示 -->
		<view class="bar" v-if="actions.length">
			<button v-for="a in actions" :key="a.key" class="bar-btn" :class="a.style" :loading="busy === a.key" :disabled="!!busy" @tap="run(a)">{{ a.label }}</button>
		</view>

		<!-- 提交进度 / 申诉 / 评价 -->
		<uni-popup ref="formPopup" type="bottom">
			<view class="sheet">
				<text class="sheet-title">{{ formTitle }}</text>
				<template v-if="formType === 'progress'">
					<view class="field"><text>完成比例</text><slider :value="form.percent" :min="0" :max="100" :step="10" show-value @change="onPercent" /></view>
				</template>
				<template v-if="formType === 'appeal'">
					<view class="field"><text>申诉类型</text>
						<view class="options"><text v-for="t in APPEAL_TYPES" :key="t.value" class="chip" :class="{ on: form.type === t.value }" @tap="form.type = t.value">{{ t.label }}</text></view>
					</view>
				</template>
				<template v-if="formType === 'review'">
					<view class="field"><text>评分</text><uni-rate v-model="form.stars" :size="24" /></view>
					<view class="field"><text>标签</text>
						<view class="options"><text v-for="t in REVIEW_TAGS" :key="t" class="chip" :class="{ on: form.tags.includes(t) }" @tap="toggleTag(t)">{{ t }}</text></view>
					</view>
				</template>
				<template v-if="formType !== 'review'">
					<textarea class="textarea" v-model="form.content" :maxlength="formType === 'progress' ? 200 : 500" :placeholder="formType === 'progress' ? '进度说明（选填）' : formType === 'comment' ? '输入想与对方沟通的细节（色号、尺寸等），请勿填写手机号或微信号' : '请说明情况，不要填写联系方式'" />
					<view class="thumbs">
						<image v-for="img in form.images" :key="img" class="thumb" :src="resolveUrl(img)" mode="aspectFill"></image>
						<view v-if="form.images.length < (formType === 'comment' ? 3 : 9)" class="thumb add" @tap="addImages"><uni-icons type="plusempty" size="28" color="#bbb"></uni-icons></view>
					</view>
				</template>
				<button class="submit" :loading="busy === 'form'" :disabled="!!busy" @tap="submitForm">提交</button>
			</view>
		</uni-popup>
	</view>
</template>

<script>
	import { getBounty, bountyAction, uploadBountyImage } from '@/api/bounty.js'
	import { resolveUrl } from '@/utils/request.js'
	import { requirePhone } from '@/utils/phone.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'
	import { STATUS, DIFFICULTY, APPEAL_TYPES, REVIEW_TAGS } from '@/common/bounty.js'

	const APPLY_STATUS = { APPLIED: '已申请', SELECTED: '已选中', UNSELECTED: '未选中', WITHDRAWN: '已撤回', ABANDONED: '已放弃' }
	const RESULT = { CONTINUE: '继续履约', EXTEND: '延期', REFUND: '全额退回发布人', PAY: '全额结算给接单人', SPLIT: '按比例分配' }

	// 悬赏详情（PRD 7.7.3–7.7.7）：操作按身份和状态显示，后端再校验一次
	export default {
		data() {
			return {
				STATUS, DIFFICULTY, APPEAL_TYPES, REVIEW_TAGS, APPLY_STATUS, RESULT,
				id: null, b: null, role: 'VIEWER', myApply: null, applies: [], progress: [], deposits: [], appeals: [], reviews: [], comments: [], autoConfirmDays: 7, overdueReclaimHours: 24, canReclaim: false,
				busy: '', formType: '', form: { percent: 0, content: '', images: [], type: 'MISMATCH', stars: 5, tags: [] }
			}
		},
		computed: {
			productPhotos() {
				const d = this.deposits.filter(x => x.kind === 'PRODUCT_IN').pop()
				return d ? this.split(d.images) : []
			},
			myReviewed() { return this.reviews.some(r => r.reviewerRole === this.role) },
			canComment() { return this.b && this.role !== 'VIEWER' && !!this.b.takerId && ['MAKING', 'ACCEPTING', 'APPEALING'].includes(this.b.status) },
			showComments() { return this.role !== 'VIEWER' && (this.canComment || this.comments.length > 0) },
			formTitle() { return { progress: '提交制作进度', comment: '发送站内留言', appeal: '发起申诉', evidence: '补充陈述和证据', review: '评价' }[this.formType] },
			notice() {
				const b = this.b
				if (!b) return null
				if (b.status === 'REVIEWING') return { type: 'info', text: '悬赏正在门店审核，奖励积分已冻结。' }
				if (b.status === 'REJECTED') return { type: 'warn', text: `审核未通过：${b.rejectReason || ''}。冻结积分已退回。` }
				if (['CANCELLED', 'EXPIRED'].includes(b.status)) return { type: 'info', text: `${b.closeReason || '悬赏已关闭'}，冻结积分已退回发布人。` }
				if (b.status === 'DONE') return { type: 'ok', text: `悬赏已完成，接单人获得 ${b.takerPoints} 积分${b.refundPoints ? `，退回发布人 ${b.refundPoints} 积分` : ''}。` }
				if (b.status === 'APPEALING') return { type: 'warn', text: '申诉处理中，门店会听取双方陈述后仲裁。' }
				if (b.status === 'ACCEPTING') return { type: 'info', text: this.role === 'PUBLISHER' ? `成品已寄存门店，请到店验收领取，或查看照片后线上确认。寄存 ${this.autoConfirmDays} 天后未验收也未申诉将自动确认。` : '成品已寄存门店，等待发布人验收。' }
				if (b.status === 'MAKING') {
					if (this.canReclaim) return { type: 'warn', text: `接单人已超过截止时间 ${this.overdueReclaimHours} 小时仍未寄存成品，你可以直接点击下方「超期收回」解约并退回全额积分，也可以选择延期。` }
					if (b.cancelRequestBy && b.cancelRequestBy !== this.role) return { type: 'warn', text: '对方申请取消这个悬赏，同意后取消并退回积分。' }
					if (b.cancelRequestBy) return { type: 'info', text: '已申请取消，等待对方同意。' }
					if (b.extendDeadline) return { type: 'warn', text: `发布人申请延期到 ${b.extendDeadline}${this.role === 'TAKER' ? '，同意后生效。' : '，等待接单人同意。'}` }
					if (b.materialMode === 'PUBLISHER' && !b.materialPicked) return { type: 'info', text: b.materialDeposited ? '发布人已寄存材料，接单人请到店领取后开始制作。' : '需要发布人先把材料寄存到门店。' }
					if (this.role === 'TAKER' && !b.startedTime) return { type: 'info', text: '点击「开始制作」后再放弃会计入违约。完成后请把成品送到门店寄存。' }
				}
				if (this.role === 'VIEWER' && this.myApply && this.myApply.status === 'UNSELECTED') return { type: 'info', text: '很遗憾，发布人选择了其他接单人。' }
				return null
			},
			actions() {
				const b = this.b
				if (!b) return []
				const list = []
				const add = (key, label, style = '') => list.push({ key, label, style })
				if (this.role === 'PUBLISHER') {
					if (b.status === 'REJECTED') add('resubmit', '修改后重提', 'primary')
					if (['REVIEWING', 'OPEN'].includes(b.status)) add('cancel', '取消悬赏', 'ghost')
					if (b.status === 'MAKING' && !b.startedTime) add('request-cancel', b.cancelRequestBy === 'TAKER' ? '同意取消' : '申请取消', 'ghost')
					if (b.status === 'MAKING') add('extend', '申请延期', 'ghost')
					if (this.canReclaim) add('reclaim', '超期收回', 'danger')
					if (['MAKING', 'ACCEPTING'].includes(b.status)) add('appeal', '申诉', 'ghost')
					if (b.status === 'ACCEPTING') add('accept', '确认验收', 'primary')
				} else if (this.role === 'TAKER') {
					if (b.status === 'MAKING' && !b.startedTime) add('request-cancel', b.cancelRequestBy === 'PUBLISHER' ? '同意取消' : '申请取消', 'ghost')
					if (b.status === 'MAKING') add('abandon', '放弃', 'ghost')
					if (b.status === 'MAKING' && b.extendDeadline) add('agree-extend', '同意延期', 'primary')
					if (['MAKING', 'ACCEPTING'].includes(b.status)) add('appeal', '申诉', 'ghost')
					if (b.status === 'MAKING' && !b.startedTime) add('start', '开始制作', 'primary')
					if (b.status === 'MAKING' && b.startedTime) add('progress', '提交进度', 'primary')
				} else if (b.status === 'OPEN') {
					if (this.myApply && this.myApply.status === 'APPLIED') add('withdraw-apply', '撤回申请', 'ghost')
					else add('apply', b.takeMode === 'FIRST' ? '立即接单' : '申请接单', 'primary')
				}
				if (b.status === 'APPEALING' && this.role !== 'VIEWER') add('evidence', '补充陈述', 'primary')
				if (b.status === 'DONE' && this.role !== 'VIEWER' && !this.myReviewed) add('review', '评价', 'primary')
				return list
			}
		},
		onLoad(options) { this.id = options.id },
		onShow() {
			preloadTemplates()
			this.load()
		},
		onPullDownRefresh() { this.load().finally(() => uni.stopPullDownRefresh()) },
		methods: {
			resolveUrl,
			split(images) { return images ? String(images).split(',').filter(Boolean) : [] },
			preview(list, current) { uni.previewImage({ urls: list.map(resolveUrl), current: resolveUrl(current) }) },
			async load() {
				try {
					const d = await getBounty(this.id)
					this.b = d.bounty
					this.role = d.role
					this.myApply = d.myApply
					this.applies = d.applies || []
					this.progress = d.progress || []
					this.deposits = d.deposits || []
					this.appeals = d.appeals || []
					this.reviews = d.reviews || []
					this.comments = d.comments || []
					if (d.autoConfirmDays) this.autoConfirmDays = d.autoConfirmDays
					if (d.overdueReclaimHours) this.overdueReclaimHours = d.overdueReclaimHours
					this.canReclaim = !!d.canReclaim
				} catch (e) {
					setTimeout(() => uni.navigateBack(), 1200)
				}
			},
			async call(action, data, success) {
				this.busy = action
				try {
					await bountyAction(this.id, action, data)
					if (success) uni.showToast({ title: success, icon: 'none' })
					await this.load()
				} catch (e) {} finally { this.busy = '' }
			},
			confirm(content) {
				return new Promise(resolve => uni.showModal({ title: '请确认', content, success: res => resolve(res.confirm) }))
			},
			async run(a) {
				const b = this.b
				switch (a.key) {
					case 'apply':
						if (!requirePhone('接取悬赏')) return
						requestSubscribe(['BOUNTY_DONE', 'BOUNTY_OVERDUE'])
						if (b.takeMode === 'FIRST' && !(await this.confirm('先到先得：提交后你立即成为接单人，请按时完成并送到门店寄存。'))) return
						return this.call('apply', {}, b.takeMode === 'FIRST' ? '接单成功' : '已申请，等待发布人选择')
					case 'withdraw-apply': return this.call('withdraw-apply', {}, '已撤回')
					case 'cancel':
						if (await this.confirm('取消后冻结的奖励积分全部退回。确定取消吗？')) this.call('cancel', {}, '已取消')
						return
					case 'request-cancel': return this.call('request-cancel', {}, b.cancelRequestBy ? '已取消悬赏' : '已发起，等待对方同意')
					case 'start':
						requestSubscribe(['BOUNTY_DONE', 'BOUNTY_OVERDUE'])
						if (await this.confirm('开始制作后再放弃会扣信用分。确定开始吗？')) this.call('start', {}, '已开始制作')
						return
					case 'abandon':
						if (await this.confirm(b.startedTime ? '已开始制作，放弃会计入违约并扣信用分。确定放弃吗？' : '放弃后悬赏回到待接单。确定放弃吗？')) this.call('abandon', {}, '已放弃')
						return
					case 'accept':
						if (await this.confirm('确认验收后奖励积分将结算给接单人，不可撤销。请先查看寄存照片或到店验收。')) this.call('accept', {}, '已确认验收')
						return
					case 'agree-extend': return this.call('agree-extend', {}, '已同意延期')
					case 'resubmit':
						uni.navigateTo({ url: `/pages/bounty-publish/bounty-publish?editId=${this.id}` })
						return
					case 'reclaim':
						if (await this.confirm(`接单人已超期 ${this.overdueReclaimHours} 小时未交付，确认收回悬赏吗？收回后全额奖励积分立即退回，接单人将计一次违约。`)) this.call('reclaim', {}, '已收回，积分已退回')
						return
					case 'extend': return this.pickExtend()
					default:
						this.formType = a.key
						this.form = { percent: this.progress.length ? this.progress[this.progress.length - 1].percent : 0, content: '', images: [], type: 'MISMATCH', stars: 5, tags: [] }
						this.$refs.formPopup.open()
				}
			},
			pickExtend() {
				const days = [1, 2, 3, 5, 7]
				uni.showActionSheet({
					itemList: days.map(d => `延期 ${d} 天`),
					success: ({ tapIndex }) => {
						const base = new Date(String(this.b.deadline).replace(/-/g, '/'))
						const d = new Date(base.getTime() + days[tapIndex] * 86400000)
						const pad = n => String(n).padStart(2, '0')
						const text = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:00`
						this.call('extend', { deadline: text }, '已申请延期，等待接单人同意')
					}
				})
			},
			onPercent(e) { this.form.percent = e.detail.value },
			toggleTag(t) {
				const i = this.form.tags.indexOf(t)
				if (i >= 0) this.form.tags.splice(i, 1)
				else this.form.tags.push(t)
			},
			openComment() {
				this.formType = 'comment'
				this.form = { percent: 0, content: '', images: [], type: 'MISMATCH', stars: 5, tags: [] }
				this.$refs.formPopup.open()
			},
			addImages() {
				const max = this.formType === 'comment' ? 3 : 9
				uni.chooseImage({
					count: max - this.form.images.length,
					sizeType: ['compressed'],
					success: async (res) => {
						uni.showLoading({ title: '上传中' })
						try {
							for (const path of res.tempFilePaths) this.form.images.push((await uploadBountyImage(path)).url)
						} catch (e) {} finally { uni.hideLoading() }
					}
				})
			},
			async submitForm() {
				const f = this.form
				const images = f.images.join(',')
				let data
				if (this.formType === 'progress') data = { percent: String(f.percent), note: f.content, images }
				else if (this.formType === 'comment') {
					if (!f.content.trim()) return uni.showToast({ title: '请输入留言内容', icon: 'none' })
					data = { content: f.content.trim(), images }
				} else if (this.formType === 'appeal') {
					if (!f.content.trim()) return uni.showToast({ title: '请说明申诉情况', icon: 'none' })
					data = { type: f.type, content: f.content, images }
				} else if (this.formType === 'evidence') {
					if (!f.content.trim()) return uni.showToast({ title: '请填写陈述', icon: 'none' })
					data = { content: f.content, images }
				} else data = { stars: String(f.stars), tags: f.tags.join(',') }
				this.busy = 'form'
				try {
					await bountyAction(this.id, this.formType, data)
					this.$refs.formPopup.close()
					uni.showToast({ title: '已提交', icon: 'none' })
					await this.load()
				} catch (e) {} finally { this.busy = '' }
			},
			select(a) {
				uni.showModal({
					title: '选定接单人',
					content: `选择「${a.nickname}」为接单人？其他申请人会收到未选中的通知。`,
					success: (res) => { if (res.confirm) this.call('select', { memberId: a.memberId }, '已选定接单人') }
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { min-height: 100vh; background: $c-page; }
	.gallery { height: 560rpx; background: #fff; }
	.gallery-img { width: 100%; height: 560rpx; }

	.card { margin: 24rpx; padding: 28rpx; @include card; }
	.head { display: flex; align-items: flex-start; justify-content: space-between; gap: 16rpx; }
	.title { font-size: 36rpx; font-weight: 700; line-height: 48rpx; color: $c-title; }
	.status { flex-shrink: 0; margin-top: 6rpx; font-size: 22rpx; padding: 4rpx 16rpx; border-radius: 16rpx; color: $c-primary; background: $c-primary-soft; }
	.status.DONE { color: $c-success; background: #E9FBEF; }
	.status.APPEALING, .status.REJECTED { color: $c-minus; background: #FDECEC; }
	.status.CANCELLED, .status.EXPIRED { color: $c-sub; background: $c-fill; }
	.reward-row { margin-top: 16rpx; display: flex; align-items: baseline; gap: 16rpx; }
	.reward { font-size: 52rpx; font-weight: 700; color: $c-accent; }
	.unit { font-size: 24rpx; font-weight: 400; }
	.sub { font-size: 22rpx; color: $c-sub; }
	.right { margin-left: auto; }
	.info { margin-top: 24rpx; padding: 14rpx 24rpx; background: $c-fill; border-radius: 20rpx; }
	.info-row { display: flex; justify-content: space-between; gap: 24rpx; padding: 10rpx 0; font-size: 24rpx; color: $c-text; }
	.section { display: block; margin-top: 28rpx; font-size: 30rpx; font-weight: 700; color: $c-title; }
	.card > .section:first-child { margin-top: 0; }
	.requirement { display: block; margin-top: 12rpx; font-size: 26rpx; color: $c-text; line-height: 42rpx; white-space: pre-wrap; }
	.publisher { margin-top: 28rpx; padding-top: 24rpx; border-top: 1rpx solid $c-line; display: flex; align-items: center; gap: 12rpx; }
	.avatar { flex-shrink: 0; width: 60rpx; height: 60rpx; border-radius: 50%; }
	.avatar-empty { background: #DBE6F3; }
	.name { font-size: 26rpx; font-weight: 600; color: $c-title; }
	.badge { font-size: 20rpx; font-weight: 400; padding: 0 10rpx; border: 1rpx solid; border-radius: 14rpx; white-space: nowrap; }

	.notice { margin: 24rpx; padding: 22rpx 26rpx; font-size: 24rpx; line-height: 36rpx; border-radius: 20rpx; color: $c-primary; background: $c-primary-soft; }
	.notice.warn { color: #D48806; background: #FFF7E6; }
	.notice.ok { color: #2E9E57; background: #E9FBEF; }

	.apply { padding: 22rpx 0; display: flex; align-items: center; gap: 16rpx; border-bottom: 1rpx solid $c-line; }
	.apply:last-child { border-bottom: none; }
	.apply-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 6rpx; }
	.apply-name { display: flex; align-items: center; gap: 8rpx; font-size: 26rpx; font-weight: 600; color: $c-title; }
	.mini {
		@include btn-reset;
		flex-shrink: 0;
		height: 60rpx; line-height: 60rpx; padding: 0 30rpx;
		font-size: 24rpx; font-weight: 600;
		border-radius: 30rpx;
		@include btn-primary;

		&::after { border: none; }
	}

	.progress { margin-top: 20rpx; padding-bottom: 20rpx; border-bottom: 1rpx solid $c-line; }
	.progress:last-child { padding-bottom: 0; border-bottom: none; }
	.progress-head { display: flex; justify-content: space-between; align-items: baseline; }
	.percent { font-size: 32rpx; font-weight: 700; color: $c-primary; }
	.progress-note { display: block; margin-top: 8rpx; font-size: 24rpx; color: $c-text; line-height: 36rpx; }
	.thumbs { margin-top: 14rpx; display: flex; flex-wrap: wrap; gap: 14rpx; }
	.thumb { width: 140rpx; height: 140rpx; border-radius: 18rpx; background: $c-fill; }
	.thumb.big { width: 200rpx; height: 200rpx; }
	.thumb.add { display: flex; align-items: center; justify-content: center; border: 2rpx dashed #C9D3E0; box-sizing: border-box; }
	.appeal { margin-top: 16rpx; }
	.evidence { margin-top: 12rpx; font-size: 24rpx; color: $c-text; line-height: 36rpx; }
	.ruling { display: block; margin-top: 14rpx; padding: 16rpx 20rpx; font-size: 24rpx; line-height: 36rpx; color: $c-text; background: $c-fill; border-radius: 16rpx; }

	.footer-space { height: 180rpx; }
	.cs-card { margin: 24rpx; padding: 22rpx 28rpx; @include card; display: flex; align-items: center; justify-content: space-between; gap: 16rpx; }
	.cs-text { font-size: 24rpx; color: $c-sub; }
	.cs-btn {
		@include btn-reset;
		flex-shrink: 0;
		height: 60rpx; line-height: 60rpx; padding: 0 26rpx;
		font-size: 24rpx; font-weight: 600; color: $c-primary;
		background: $c-primary-soft;
		border-radius: 30rpx;

		&::after { border: none; }
	}
	.bar { position: fixed; left: 0; right: 0; bottom: 0; padding: 20rpx 24rpx calc(20rpx + env(safe-area-inset-bottom)); background: #fff; display: flex; gap: 16rpx; box-shadow: 0 -6rpx 24rpx rgba(31, 78, 150, .08); }
	.bar-btn {
		@include btn-reset;
		flex: 1;
		height: 84rpx; line-height: 84rpx;
		font-size: 28rpx; font-weight: 600; color: $c-text;
		background: $c-fill;
		border-radius: 42rpx;

		&::after { border: none; }
	}
	.bar-btn.primary { @include btn-primary; }
	.bar-btn.ghost { @include btn-soft; }
	.bar-btn.danger { color: #fff; background: $c-minus; }

	.comment-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6rpx; }
	.comment-head .section { margin-top: 0; }
	.comment-add { font-size: 24rpx; font-weight: 600; color: $c-primary; padding: 6rpx 22rpx; background: $c-primary-soft; border-radius: 24rpx; }
	.comment-empty { padding: 28rpx 0 8rpx; text-align: center; font-size: 24rpx; color: $c-sub; }
	.comment-item { margin-top: 18rpx; padding: 20rpx 22rpx; background: $c-fill; border-radius: 18rpx; }
	.comment-item.mine { background: $c-primary-soft; }
	.comment-meta { display: flex; align-items: center; justify-content: space-between; gap: 12rpx; margin-bottom: 8rpx; }
	.comment-role { font-size: 24rpx; font-weight: 600; color: $c-title; }
	.comment-body { display: block; font-size: 26rpx; color: $c-text; line-height: 38rpx; white-space: pre-wrap; }

	.sheet { padding: 36rpx 28rpx calc(32rpx + env(safe-area-inset-bottom)); background: #fff; border-radius: 32rpx 32rpx 0 0; }
	.sheet-title { display: block; margin-bottom: 24rpx; font-size: 32rpx; font-weight: 700; color: $c-title; }
	.field { margin-bottom: 24rpx; font-size: 26rpx; color: $c-title; }
	.options { margin-top: 14rpx; display: flex; flex-wrap: wrap; gap: 14rpx; }
	.chip { padding: 10rpx 24rpx; font-size: 24rpx; color: $c-text; background: $c-fill; border-radius: 28rpx; }
	.chip.on { font-weight: 600; color: #fff; background: $c-primary; }
	.textarea { width: 100%; height: 200rpx; padding: 20rpx 24rpx; box-sizing: border-box; font-size: 26rpx; line-height: 38rpx; background: $c-fill; border-radius: 18rpx; }
	.submit {
		@include btn-reset;
		margin-top: 28rpx;
		height: 88rpx; line-height: 88rpx;
		font-size: 30rpx; font-weight: 600;
		border-radius: 44rpx;
		@include btn-primary;

		&::after { border: none; }
	}
</style>
