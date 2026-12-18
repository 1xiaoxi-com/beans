<template>
	<view class="page">
		<view class="card">
			<view class="field">
				<text class="label">标题</text>
				<input class="input" v-model="form.title" maxlength="50" placeholder="如：星空小鹿挂件" />
			</view>
			<view class="field">
				<text class="label">参考图（1-9 张）</text>
				<view class="thumbs">
					<view v-for="(img, i) in images" :key="img" class="thumb-wrap">
						<image class="thumb" :src="resolveUrl(img)" mode="aspectFill"></image>
						<text class="remove" @tap="images.splice(i, 1)">×</text>
					</view>
					<view v-if="images.length < 9" class="thumb add" @tap="addImages"><uni-icons type="plusempty" size="28" color="#bbb"></uni-icons></view>
				</view>
			</view>
			<view class="field">
				<text class="label">制作要求</text>
				<textarea class="textarea" v-model="form.requirement" maxlength="1000" placeholder="尺寸、颜色、色号、细节要求等。不要填写手机号、微信号等联系方式" />
			</view>
			<view class="field">
				<text class="label">难度</text>
				<view class="options"><text v-for="d in DIFFICULTY_OPTIONS" :key="d.value" class="chip" :class="{ on: form.difficulty === d.value }" @tap="form.difficulty = d.value">{{ d.label }}</text></view>
			</view>
			<view class="field">
				<text class="label">豆子规格</text>
				<view class="options"><text v-for="b in BEAD_SIZES" :key="b" class="chip" :class="{ on: form.beadSize === b }" @tap="form.beadSize = b">{{ b }}</text></view>
			</view>
			<view class="field">
				<text class="label">成品形式</text>
				<view class="options"><text v-for="p in PRODUCT_FORMS" :key="p" class="chip" :class="{ on: form.productForm === p }" @tap="form.productForm = p">{{ p }}</text></view>
			</view>
			<view class="field">
				<text class="label">成品尺寸（选填）</text>
				<input class="input" v-model="form.finishedSize" maxlength="50" placeholder="如：约 10cm × 10cm" />
			</view>
		</view>

		<view class="card">
			<view class="field">
				<text class="label">奖励积分</text>
				<input class="input" type="number" v-model="form.reward" :placeholder="`不低于 ${minReward}，可用 ${points}`" />
				<text class="hint">发布时冻结，完成验收后结算给接单人；取消、拒绝、过期全额退回</text>
			</view>
			<view class="field">
				<text class="label">截止时间</text>
				<picker mode="date" :start="minDate" :value="form.date" @change="onDate">
					<view class="input picker">{{ form.date || '请选择日期' }} {{ form.date ? '20:00' : '' }}</view>
				</picker>
				<text class="hint">接单人完成并送到门店寄存的最晚时间</text>
			</view>
			<view class="field">
				<text class="label">材料</text>
				<view class="options">
					<text class="chip" :class="{ on: form.materialMode === 'SELF' }" @tap="form.materialMode = 'SELF'">接单人自备</text>
					<text class="chip" :class="{ on: form.materialMode === 'PUBLISHER' }" @tap="form.materialMode = 'PUBLISHER'">我提供（到店寄存）</text>
				</view>
			</view>
			<view class="field">
				<text class="label">接单方式</text>
				<view class="options">
					<text class="chip" :class="{ on: form.takeMode === 'SELECT' }" @tap="form.takeMode = 'SELECT'">我来选定</text>
					<text class="chip" :class="{ on: form.takeMode === 'FIRST' }" @tap="form.takeMode = 'FIRST'">先到先得</text>
				</view>
			</view>
		</view>

		<view class="agree" @tap="agreed = !agreed">
			<view class="check" :class="{ on: agreed }"><uni-icons v-if="agreed" type="checkmarkempty" size="14" color="#fff"></uni-icons></view>
			<text>我已阅读并同意</text>
			<text class="link" @tap.stop="openRules">《悬赏规则》</text>
		</view>
		<button class="submit" :loading="submitting" :disabled="submitting" @tap="submit">{{ editId ? '保存并重新提交审核' : '提交审核' }}</button>
	</view>
</template>

<script>
	import { publishBounty, resubmitBounty, getBounty, uploadBountyImage, getBountyRules } from '@/api/bounty.js'
	import { getAssets } from '@/api/member.js'
	import { resolveUrl } from '@/utils/request.js'
	import { requirePhone } from '@/utils/phone.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'
	import { DIFFICULTY_OPTIONS, BEAD_SIZES, PRODUCT_FORMS } from '@/common/bounty.js'

	function dateText(d) {
		const pad = n => String(n).padStart(2, '0')
		return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
	}

	// 发布悬赏（PRD 7.7.2）：提交后冻结奖励积分，经内容检测和门店审核后在大厅展示
	export default {
		data() {
			return {
				DIFFICULTY_OPTIONS, BEAD_SIZES, PRODUCT_FORMS,
				editId: null, minReward: 50, points: 0, images: [], agreed: false, submitting: false,
				minDate: dateText(new Date(Date.now() + 86400000)),
				form: { title: '', requirement: '', difficulty: 'EASY', beadSize: '2.6mm', productForm: '挂件', finishedSize: '', reward: '', date: '', materialMode: 'SELF', takeMode: 'SELECT' }
			}
		},
		async onLoad(options) {
			requirePhone('发布悬赏')
			// 最低奖励积分读后台规则；取不到时按默认值，提交时后端还会再校验
			getBountyRules().then(res => { if (res && res.minReward) this.minReward = res.minReward }).catch(() => {})
			if (options && options.editId) {
				this.editId = options.editId
				uni.setNavigationBarTitle({ title: '修改重提悬赏' })
				try {
					const d = await getBounty(this.editId)
					const b = d.bounty
					if (b) {
						this.images = (b.images || []).slice()
						const dl = b.deadline ? String(b.deadline).slice(0, 10) : ''
						this.form = {
							title: b.title || '',
							requirement: b.requirement || '',
							difficulty: b.difficulty || 'EASY',
							beadSize: b.beadSize || '2.6mm',
							productForm: b.productForm || '挂件',
							finishedSize: b.finishedSize || '',
							reward: b.reward ? String(b.reward) : '',
							date: dl >= this.minDate ? dl : '',
							materialMode: b.materialMode || 'SELF',
							takeMode: b.takeMode || 'SELECT'
						}
						this.agreed = true
					}
				} catch (e) {}
			}
		},
		async onShow() {
			preloadTemplates()
			try { this.points = (await getAssets(false)).points } catch (e) {}
		},
		methods: {
			resolveUrl,
			onDate(e) { this.form.date = e.detail.value },
			openRules() { uni.navigateTo({ url: '/pages/agreement/agreement?code=BOUNTY' }) },
			addImages() {
				uni.chooseImage({
					count: 9 - this.images.length,
					sizeType: ['compressed'],
					success: async (res) => {
						uni.showLoading({ title: '上传中' })
						try {
							for (const path of res.tempFilePaths) this.images.push((await uploadBountyImage(path)).url)
						} catch (e) {} finally { uni.hideLoading() }
					}
				})
			},
			async submit() {
				if (!requirePhone('发布悬赏')) return
				const f = this.form
				const reward = parseInt(f.reward, 10)
				const tip = !f.title.trim() ? '请填写标题' : !this.images.length ? '请上传至少 1 张参考图' : !f.requirement.trim() ? '请填写制作要求'
					: !(reward >= this.minReward) ? `奖励积分不能低于 ${this.minReward}` : reward > this.points ? '可用积分不足' : !f.date ? '请选择截止时间' : !this.agreed ? '请先阅读并同意《悬赏规则》' : ''
				if (tip) return uni.showToast({ title: tip, icon: 'none' })
				requestSubscribe(['BOUNTY_TAKEN', 'BOUNTY_ACCEPTING', 'BOUNTY_DONE'])
				this.submitting = true
				try {
					const payload = {
						agreed: 'true', title: f.title.trim(), requirement: f.requirement.trim(), images: this.images.join(','),
						difficulty: f.difficulty, beadSize: f.beadSize, productForm: f.productForm, finishedSize: f.finishedSize.trim(),
						reward: String(reward), deadline: `${f.date} 20:00:00`, materialMode: f.materialMode, takeMode: f.takeMode
					}
					const res = this.editId ? await resubmitBounty(this.editId, payload) : await publishBounty(payload)
					uni.showToast({ title: this.editId ? '已重新提交审核' : '已提交，等待门店审核', icon: 'none' })
					setTimeout(() => uni.redirectTo({ url: '/pages/bounty-detail/bounty-detail?id=' + (res.id || this.editId) }), 800)
				} catch (e) {} finally { this.submitting = false }
			}
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page { @include page; }

	.card { margin-bottom: 24rpx; padding: 32rpx 28rpx; @include card; }
	.field { margin-bottom: 32rpx; }
	.field:last-child { margin-bottom: 0; }
	.label { display: block; margin-bottom: 14rpx; font-size: 26rpx; font-weight: 600; color: $c-title; }
	.input { height: 84rpx; padding: 0 24rpx; font-size: 26rpx; color: $c-title; background: $c-fill; border-radius: 18rpx; }
	.picker { line-height: 84rpx; }
	.textarea { width: 100%; height: 220rpx; padding: 20rpx 24rpx; box-sizing: border-box; font-size: 26rpx; line-height: 38rpx; color: $c-title; background: $c-fill; border-radius: 18rpx; }
	.hint { display: block; margin-top: 10rpx; font-size: 22rpx; color: $c-sub; line-height: 32rpx; }
	.options { display: flex; flex-wrap: wrap; gap: 14rpx; }
	.chip {
		padding: 12rpx 28rpx;
		font-size: 24rpx;
		color: $c-text;
		background: $c-fill;
		border-radius: 30rpx;

		&.on { font-weight: 600; color: #fff; background: $c-primary; }
	}
	.thumbs { display: flex; flex-wrap: wrap; gap: 14rpx; }
	.thumb-wrap { position: relative; }
	.thumb { display: block; width: 150rpx; height: 150rpx; border-radius: 18rpx; background: $c-fill; }
	.thumb.add { display: flex; align-items: center; justify-content: center; border: 2rpx dashed #C9D3E0; box-sizing: border-box; }
	.remove { position: absolute; top: -10rpx; right: -10rpx; width: 36rpx; height: 36rpx; line-height: 32rpx; text-align: center; font-size: 28rpx; color: #fff; background: rgba(0, 0, 0, .5); border-radius: 50%; }
	.agree { margin: 8rpx 4rpx 28rpx; display: flex; align-items: center; gap: 12rpx; font-size: 26rpx; color: $c-text; }
	.check { flex-shrink: 0; width: 36rpx; height: 36rpx; border: 2rpx solid $c-faint; border-radius: 50%; display: flex; align-items: center; justify-content: center; box-sizing: border-box; }
	.check.on { background: $c-primary; border-color: $c-primary; }
	.link { color: $c-primary; }
	.submit {
		@include btn-reset;
		height: 92rpx; line-height: 92rpx;
		font-size: 30rpx; font-weight: 600;
		border-radius: 46rpx;
		@include btn-primary;

		&::after { border: none; }
	}
</style>
