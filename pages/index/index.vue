<template>
	<view class="page">
		<!-- 会员卡片（PRD 7.2）：头像、昵称、称号、余额、积分、会员码 -->
		<view class="member">
			<image class="hero-bg" src="/static/img/card-bg.jpg" mode="aspectFill"></image>
			<view class="member-top">
				<image v-if="avatar" class="member-avatar" :src="avatar" mode="aspectFill"></image>
				<view v-else class="member-avatar member-avatar-empty"><uni-icons type="person-filled" size="28" color="#fff"></uni-icons></view>
				<view class="member-info">
					<view class="member-line">
						<text class="member-name">{{ member.nickname || '微信用户' }}</text>
						<text v-if="member.title" class="member-title" @tap="goTitles">{{ member.title }}</text>
					</view>
					<text class="member-no">{{ member.memberNo || '会员' }}</text>
				</view>
				<button class="code-btn" hover-class="code-btn-hover" @tap="goCode">
					<uni-icons type="scan" size="16" color="#007AFF"></uni-icons>
					<text>会员码</text>
				</button>
			</view>
			<view class="member-assets">
				<view class="asset" @tap="goBalance">
					<text class="asset-num">¥{{ money(assets.balance) }}</text>
					<text class="asset-label">余额</text>
				</view>
				<view class="asset-divider"></view>
				<view class="asset" @tap="goPoints">
					<text class="asset-num">{{ assets.points }}</text>
					<text class="asset-label">可用积分</text>
				</view>
			</view>
		</view>

		<!-- 公告（后台「内容管理 → 公告管理」配置，没有上架公告时整栏隐藏） -->
		<view class="notice" v-if="notices.length">
			<view class="notice-icon">
				<uni-icons type="sound-filled" size="16" color="#007AFF"></uni-icons>
			</view>
			<swiper class="notice-swiper" vertical :autoplay="notices.length > 1" circular :interval="3000" :duration="500" @change="onNoticeChange">
				<swiper-item v-for="n in notices" :key="n.id">
					<text class="notice-text" @tap="openLink(n)">{{ n.content }}</text>
				</swiper-item>
			</swiper>
			<uni-icons v-if="currentNoticeLinkable" type="right" size="14" color="#C0C6CF"></uni-icons>
		</view>

		<!-- 活动轮播（后台「内容管理 → 轮播图管理」配置：有图片显示图片，否则显示渐变色） -->
		<swiper v-if="banners.length" class="banner" :autoplay="banners.length > 1" circular :interval="3500" :duration="600" :indicator-dots="banners.length > 1" indicator-color="rgba(255,255,255,.5)" indicator-active-color="#fff">
			<swiper-item v-for="a in banners" :key="a.id">
				<view class="banner-card" :style="bannerStyle(a)" @tap="openLink(a)">
					<image v-if="a.imageUrl" class="banner-image" :src="resolveUrl(a.imageUrl)" mode="aspectFill"></image>
					<view v-if="a.imageUrl" class="banner-shade"></view>
					<text v-if="a.tag" class="banner-tag">{{ a.tag }}</text>
					<view class="banner-body">
						<text class="banner-title">{{ a.title }}</text>
						<text v-if="a.subTitle" class="banner-sub">{{ a.subTitle }}</text>
					</view>
				</view>
			</swiper-item>
		</swiper>

		<!-- 功能入口（PRD 5.1）：预约和充值用带底图的大卡片，其余四个排成一行 -->
		<view class="feature">
			<view class="feature-card" v-for="f in features" :key="f.label" :class="f.cls" hover-class="pressed" @tap="onShortcut(f)">
				<image class="feature-bg" :src="f.img" mode="aspectFill"></image>
				<text class="feature-title">{{ f.label }}</text>
				<text class="feature-sub">{{ f.sub }}</text>
				<view class="feature-go">
					<text>{{ f.go }}</text>
					<uni-icons type="right" size="12" :color="f.color"></uni-icons>
				</view>
			</view>
		</view>
		<view class="grid">
			<view class="grid-item" v-for="g in shortcuts" :key="g.label" hover-class="pressed" @tap="onShortcut(g)">
				<view class="grid-icon" :style="{ background: g.bg }">
					<uni-icons :type="g.icon" size="26" :color="g.color"></uni-icons>
				</view>
				<text class="grid-label">{{ g.label }}</text>
			</view>
		</view>

		<!-- 团购套餐（PRD 7.2）：封面、时长、储值价、平台参考价、可得积分，按钮「充值后到店使用」 -->
		<view class="section">
			<view class="section-head">
				<view class="section-bead"></view>
				<text class="section-title">到店套餐</text>
				<view class="section-more" @tap="goPackages">
					<text>查看全部</text>
					<uni-icons type="right" size="14" color="#86909C"></uni-icons>
				</view>
			</view>
			<view v-if="packages.length" class="packages">
				<view class="package" v-for="p in packages" :key="p.id" hover-class="pressed" @tap="goPackages">
					<image class="package-cover" :src="packageCover(p)" mode="aspectFill"></image>
					<view class="package-body">
						<view class="package-head">
							<text class="package-name">{{ p.name }}</text>
							<text class="package-tag">{{ p.durationMinutes ? p.durationMinutes + ' 分钟' : (p.bizType === 'NAIL' ? '美甲' : '按次') }}</text>
						</view>
						<view class="package-price">
							<text class="package-stored">¥{{ money(p.storedPrice) }}</text>
							<text v-if="p.platformPrice" class="package-platform">平台 ¥{{ money(p.platformPrice) }}</text>
						</view>
						<view class="package-meta">
							<text v-if="Number(p.saving) > 0" class="package-chip save">储值比平台省 ¥{{ money(p.saving) }}</text>
							<text class="package-chip">可得 {{ p.points }} 积分</text>
						</view>
						<button class="package-btn" @tap.stop="goRecharge">充值后到店使用</button>
					</view>
				</view>
			</view>
			<view v-else class="packages-empty">门店暂未上架套餐</view>
		</view>

		<!-- 热门悬赏（PRD 7.2）：悬赏大厅前几条待接单的悬赏；没有时不显示这个区块 -->
		<view v-if="hotBounties.length" class="section">
			<view class="section-head">
				<view class="section-bead"></view>
				<text class="section-title">热门悬赏</text>
				<view class="section-more" @tap="goBounty">
					<text>查看全部</text>
					<uni-icons type="right" size="14" color="#86909C"></uni-icons>
				</view>
			</view>
			<view class="bounties">
				<view class="bounty" v-for="b in hotBounties" :key="b.id" hover-class="pressed" @tap="openBounty(b)">
					<image class="bounty-cover" :src="bountyCover(b)" mode="aspectFill"></image>
					<view class="bounty-body">
						<text class="bounty-title">{{ b.title }}</text>
						<view class="bounty-tags">
							<text class="bounty-tag">{{ DIFFICULTY[b.difficulty] }}</text>
							<text class="bounty-tag">{{ b.beadSize }}</text>
						</view>
						<view class="bounty-foot">
							<text class="bounty-reward">{{ b.reward }}<text class="bounty-unit"> 积分</text></text>
							<text class="bounty-deadline">{{ deadlineText(b.deadline) }}</text>
						</view>
					</view>
				</view>
			</view>
		</view>

		<!-- 门店信息（后台「业务规则」配置，接口没返回时用默认值） -->
		<view class="store">
			<view class="store-head">
				<view class="store-bead"></view>
				<text class="store-name">{{ store.name }}</text>
			</view>
			<view class="store-row" @tap="openMap">
				<view class="store-icon"><uni-icons type="location-filled" size="16" color="#007AFF"></uni-icons></view>
				<text class="store-text">{{ store.address }}</text>
			</view>
			<view class="store-row">
				<view class="store-icon"><uni-icons type="calendar-filled" size="16" color="#007AFF"></uni-icons></view>
				<text class="store-text">{{ store.hours }}</text>
			</view>
			<view class="store-row" @tap="callPhone">
				<view class="store-icon"><uni-icons type="phone-filled" size="16" color="#007AFF"></uni-icons></view>
				<text class="store-text store-phone">{{ store.phone }}</text>
			</view>
			<view class="store-actions">
				<button class="btn btn-ghost" @tap="openMap">导航到店</button>
				<button class="btn btn-primary" @tap="goBooking">立即预约</button>
			</view>
		</view>

		<view class="footer-space"></view>
	</view>
</template>

<script>
	import { STORE, PACKAGE_COVERS } from '@/common/data.js'
	import { getHomeContent, getPackages } from '@/api/home.js'
	import { getAssets } from '@/api/member.js'
	import { listHall } from '@/api/bounty.js'
	import { DIFFICULTY, deadlineText } from '@/common/bounty.js'
	import { authState } from '@/utils/auth.js'
	import { resolveUrl } from '@/utils/request.js'
	import { openLink } from '@/utils/nav.js'
	import { preloadTemplates, requestSubscribe } from '@/utils/subscribe.js'

	const CONTENT_CACHE_KEY = 'beanapp_home_content'
	// 回到首页时超过该时长才重新拉取，避免频繁切 Tab 时重复请求
	const REFRESH_INTERVAL = 60 * 1000

	function readCache() {
		try { return uni.getStorageSync(CONTENT_CACHE_KEY) || null } catch (e) { return null }
	}

	export default {
		data() {
			// 先展示上次缓存的内容，接口返回后再刷新，避免首页空白闪烁
			const cache = readCache()
			return {
				auth: authState,
				assets: { points: 0, balance: 0 },
				packages: [],
				// 热门悬赏：悬赏大厅前 3 条待接单的悬赏
				hotBounties: [],
				DIFFICULTY,
				store: STORE,
				notices: (cache && cache.notices) || [],
				banners: (cache && cache.banners) || [],
				noticeIndex: 0,
				loadedAt: 0,
				// 功能入口按 PRD 5.1：充值、邀请有礼、积分兑换、拼豆悬赏、到店预约、门店导航
				// 两张大卡片底图的主体在右下角，副标题不要超过 7 个字，再长会压到图上
				features: [
					{ label: '到店预约', sub: '拼豆、美甲留位', go: '去预约', cls: 'book', img: '/static/img/feature-booking.jpg', color: '#007AFF', url: '/pages/booking/booking' },
					{ label: '充值', sub: '充值后到店使用', go: '去充值', cls: 'pay', img: '/static/img/feature-recharge.jpg', color: '#F2721E', url: '/pages/recharge/recharge' }
				],
				shortcuts: [
					{ label: '邀请有礼', icon: 'personadd-filled', color: '#FF6A3D', bg: '#FFF1E8', url: '/pages/invite/invite' },
					{ label: '积分兑换', icon: 'gift-filled', color: '#3EB75F', bg: '#E9FBEF', tab: 'exchange' },
					{ label: '拼豆悬赏', icon: 'star-filled', color: '#FF9500', bg: '#FFF4E0', tab: 'bounty' },
					{ label: '门店导航', icon: 'location-filled', color: '#007AFF', bg: '#EAF3FF', action: 'map' }
				]
			}
		},
		computed: {
			member() { return this.auth.member || {} },
			avatar() { return this.member.avatar ? resolveUrl(this.member.avatar) : '' },
			currentNoticeLinkable() {
				const n = this.notices[this.noticeIndex]
				return !!(n && n.linkType === 'PAGE' && n.linkUrl)
			}
		},
		onShow() {
			preloadTemplates()
			if (Date.now() - this.loadedAt > REFRESH_INTERVAL) this.loadContent()
			this.loadAssets()
		},
		onPullDownRefresh() {
			this.loadAssets()
			this.loadContent(true).finally(() => uni.stopPullDownRefresh())
		},
		methods: {
			resolveUrl,
			openLink,
			deadlineText,
			async loadAssets() {
				try { this.assets = await getAssets(false) } catch (e) {}
			},
			async loadContent(showErr = false) {
				try {
					const res = await getHomeContent(showErr)
					this.notices = res.notices || []
					this.banners = res.banners || []
					// 门店信息改为后台「业务规则」配置，接口没返回时保留默认值
					if (res.store && res.store.name) this.store = Object.assign({}, this.store, res.store)
					this.noticeIndex = 0
					this.loadedAt = Date.now()
					try { uni.setStorageSync(CONTENT_CACHE_KEY, { notices: this.notices, banners: this.banners }) } catch (e) {}
				} catch (e) {
					// 加载失败时保留缓存内容；401 会由 request 统一带回登录页
				}
				try { this.packages = await getPackages(false) } catch (e) {}
				try { this.hotBounties = (await listHall({ pageNum: 1, pageSize: 3, sort: 'NEW' }, false)).rows || [] } catch (e) {}
			},
			onNoticeChange(e) { this.noticeIndex = e.detail.current },
			// 有图片时图片铺满，渐变色作为图片加载前的底色
			bannerStyle(a) {
				return { background: `linear-gradient(135deg,${a.bgStart || '#4DA3FF'} 0%,${a.bgEnd || '#007AFF'} 100%)` }
			},
			money(value) { return Number(value || 0).toFixed(2) },
			// 套餐封面：后台传了就用传的，没传时按项目用默认图
			packageCover(p) { return p.cover ? resolveUrl(p.cover) : (PACKAGE_COVERS[p.bizType] || PACKAGE_COVERS.BEAD) },
			goPackages() { uni.navigateTo({ url: '/pages/packages/packages' }) },
			goCode() {
				requestSubscribe(['SETTLE'])
				uni.navigateTo({ url: '/pages/code/code' })
			},
			goPoints() { uni.navigateTo({ url: '/pages/points/points' }) },
			goBalance() { uni.navigateTo({ url: '/pages/balance/balance' }) },
			goRecharge() { uni.navigateTo({ url: '/pages/recharge/recharge' }) },
			goTitles() { uni.navigateTo({ url: '/pages/titles/titles' }) },
			goBooking() { uni.navigateTo({ url: '/pages/booking/booking' }) },
			goBounty() { uni.switchTab({ url: '/pages/bounty/bounty' }) },
			openBounty(b) { uni.navigateTo({ url: '/pages/bounty-detail/bounty-detail?id=' + b.id }) },
			bountyCover(b) { return b.images && b.images[0] ? resolveUrl(b.images[0]) : '' },
			onShortcut(g) {
				if (g.url) return uni.navigateTo({ url: g.url })
				if (g.tab) return uni.switchTab({ url: `/pages/${g.tab}/${g.tab}` })
				if (g.action === 'map') return this.openMap()
			},
			openMap() {
				// 门店坐标由后台配置，没填时不要打开 (0,0)
				if (!Number(this.store.latitude) || !Number(this.store.longitude)) {
					return uni.showToast({ title: '门店坐标未配置，请电话联系门店', icon: 'none' })
				}
				uni.openLocation({
					latitude: Number(this.store.latitude),
					longitude: Number(this.store.longitude),
					name: this.store.name,
					address: this.store.address,
					scale: 16
				})
			},
			callPhone() { uni.makePhoneCall({ phoneNumber: this.store.phone }) }
		}
	}
</script>

<style lang="scss" scoped>
	@import '@/common/theme.scss';

	.page {
		min-height: 100vh;
		padding: 0 24rpx 48rpx;
		box-sizing: border-box;
		@include page-top-fade;
	}

	.pressed { opacity: .8; }

	.member {
		margin-top: 16rpx;
		padding: 32rpx 28rpx 28rpx;
		@include hero-card;

		&-top { display: flex; align-items: center; gap: 20rpx; }
		&-avatar { flex-shrink: 0; width: 100rpx; height: 100rpx; border: 4rpx solid rgba(255, 255, 255, .65); border-radius: 50%; box-sizing: border-box; }
		&-avatar-empty { background: rgba(255, 255, 255, .28); display: flex; align-items: center; justify-content: center; }
		&-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 8rpx; }
		&-line { display: flex; align-items: center; gap: 12rpx; }
		&-name { min-width: 0; font-size: 34rpx; font-weight: 700; @include ellipsis; }
		&-title { flex-shrink: 0; font-size: 20rpx; padding: 2rpx 14rpx; background: rgba(255, 255, 255, .24); border-radius: 16rpx; }
		&-no { font-size: 22rpx; opacity: .85; }
		&-assets { margin-top: 28rpx; padding: 24rpx 0; display: flex; align-items: center; background: rgba(255, 255, 255, .15); border-radius: 24rpx; }
	}
	.hero-bg { @include card-bg; }

	.code-btn {
		@include btn-reset;
		flex-shrink: 0;
		display: flex; align-items: center; gap: 8rpx;
		height: 64rpx; line-height: 64rpx; padding: 0 26rpx;
		font-size: 24rpx; font-weight: 600; color: $c-primary;
		background: #fff;
		border-radius: 32rpx;

		&::after { border: none; }
	}
	.code-btn-hover { opacity: .85; }

	.asset {
		flex: 1; display: flex; flex-direction: column; align-items: center; gap: 6rpx;

		&-num { font-size: 44rpx; font-weight: 700; line-height: 1.2; }
		&-label { font-size: 22rpx; opacity: .85; }
		&-divider { width: 1rpx; height: 56rpx; background: rgba(255, 255, 255, .3); }
	}

	.notice {
		margin-top: 20rpx;
		padding: 0 24rpx 0 14rpx;
		height: 72rpx;
		display: flex;
		align-items: center;
		gap: 14rpx;
		@include card;
		border-radius: 36rpx;

		&-icon {
			flex-shrink: 0;
			width: 48rpx; height: 48rpx;
			display: flex; align-items: center; justify-content: center;
			background: $c-primary-soft;
			border-radius: 50%;
		}
		&-swiper { flex: 1; height: 72rpx; }
		&-text {
			display: block;
			font-size: 24rpx;
			color: $c-text;
			line-height: 72rpx;
			@include ellipsis;
		}
	}

	.banner {
		margin-top: 20rpx;
		height: 280rpx;
		border-radius: $radius-card;
		overflow: hidden;

		&-card {
			height: 280rpx;
			padding: 32rpx;
			color: #fff;
			position: relative;
			overflow: hidden;
			box-sizing: border-box;
		}

		// 背景图铺满卡片，文字叠在图片之上
		&-image {
			position: absolute;
			left: 0;
			top: 0;
			width: 100%;
			height: 100%;
		}

		// 有图片时在下半部分压一层渐暗，保证白色标题在浅色图片上也看得清
		&-shade {
			position: absolute;
			left: 0;
			right: 0;
			bottom: 0;
			height: 65%;
			background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, .38) 100%);
		}

		&-tag {
			position: relative;
			display: inline-block;
			padding: 4rpx 16rpx;
			font-size: 22rpx;
			background: rgba(255, 255, 255, .25);
			border-radius: 20rpx;
		}

		// 固定在底部，有无角标时标题位置一致
		&-body {
			position: absolute;
			left: 32rpx;
			right: 32rpx;
			bottom: 44rpx;
			text-shadow: 0 2rpx 8rpx rgba(0, 0, 0, .18);
		}

		&-title {
			display: block;
			font-size: 38rpx;
			font-weight: 700;
			@include ellipsis;
		}

		&-sub {
			display: block;
			margin-top: 12rpx;
			font-size: 24rpx;
			opacity: .9;
			@include ellipsis;
		}
	}

	.feature { margin-top: 24rpx; display: flex; gap: 20rpx; }
	.feature-card {
		position: relative;
		z-index: 0;
		flex: 1;
		min-width: 0;
		height: 240rpx;
		padding: 28rpx 28rpx 24rpx;
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		box-sizing: border-box;
		border-radius: $radius-card;
		overflow: hidden;

		// 底图显示出来之前的底色
		&.book { background: linear-gradient(135deg, #E1EEFF 0%, #C6DEFF 100%); }
		&.pay { background: linear-gradient(135deg, #FFF0E0 0%, #FFD9BA 100%); }
	}
	// 底图和卡片同比例（341×240），主体在右下角，文字只排在左半边
	.feature-bg { @include bg-fill; }
	.feature-title { font-size: 34rpx; font-weight: 700; color: $c-title; }
	.feature-sub { margin-top: 8rpx; font-size: 22rpx; color: $c-text; }
	.feature-go {
		margin-top: auto;
		height: 44rpx;
		padding: 0 14rpx 0 18rpx;
		display: flex;
		align-items: center;
		gap: 4rpx;
		font-size: 22rpx;
		font-weight: 600;
		background: rgba(255, 255, 255, .8);
		border-radius: 22rpx;
	}
	.book .feature-go { color: $c-primary; }
	.pay .feature-go { color: #F2721E; }

	.grid {
		margin-top: 20rpx;
		padding: 28rpx 8rpx 24rpx;
		display: flex;
		@include card;

		&-item { flex: 1; display: flex; flex-direction: column; align-items: center; }

		&-icon {
			width: 92rpx;
			height: 92rpx;
			border-radius: 30rpx;
			display: flex;
			align-items: center;
			justify-content: center;
		}

		&-label {
			margin-top: 14rpx;
			font-size: 24rpx;
			color: $c-text;
		}
	}

	.section {
		margin-top: 40rpx;

		&-head { display: flex; align-items: center; padding: 0 4rpx; }
		&-bead { margin-right: 12rpx; @include bead; }
		&-title { flex: 1; font-size: 32rpx; font-weight: 700; color: $c-title; }
		&-more { display: flex; align-items: center; gap: 4rpx; font-size: 24rpx; color: $c-sub; }
	}

	.packages {
		margin-top: 4rpx;
		display: flex;
		flex-wrap: wrap;
		justify-content: space-between;

		&-empty { margin-top: 24rpx; padding: 64rpx 0; text-align: center; font-size: 24rpx; color: $c-sub; @include card; }
	}

	.bounties { margin-top: 20rpx; display: flex; flex-direction: column; gap: 16rpx; }

	.bounty {
		padding: 20rpx;
		display: flex;
		gap: 20rpx;
		@include card;

		&-cover { flex-shrink: 0; width: 144rpx; height: 144rpx; border-radius: 16rpx; background: #E8F0FB; }
		&-body { flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: space-between; }
		&-title { font-size: 28rpx; font-weight: 600; color: $c-title; @include ellipsis; }
		&-tags { display: flex; flex-wrap: wrap; gap: 8rpx; }
		&-tag { font-size: 20rpx; color: $c-sub; padding: 2rpx 12rpx; background: $c-fill; border-radius: 12rpx; }
		&-foot { display: flex; align-items: baseline; justify-content: space-between; }
		&-reward { font-size: 32rpx; font-weight: 700; color: $c-accent; }
		&-unit { font-size: 22rpx; font-weight: 400; }
		&-deadline { font-size: 20rpx; color: $c-sub; }
	}

	.package {
		width: 341rpx;
		margin-top: 20rpx;
		display: flex;
		flex-direction: column;
		overflow: hidden;
		@include card;

		&-cover { flex-shrink: 0; width: 341rpx; height: 240rpx; background: #E8F0FB; }
		&-body { flex: 1; padding: 20rpx 24rpx 24rpx; display: flex; flex-direction: column; }
		&-head { display: flex; align-items: flex-start; justify-content: space-between; gap: 8rpx; }
		&-name { flex: 1; min-width: 0; font-size: 28rpx; font-weight: 600; line-height: 38rpx; color: $c-title; }
		&-tag { flex-shrink: 0; margin-top: 4rpx; font-size: 20rpx; color: $c-primary; background: $c-primary-soft; padding: 2rpx 12rpx; border-radius: 14rpx; }
		&-price { margin-top: 16rpx; display: flex; align-items: baseline; gap: 10rpx; }
		&-stored { font-size: 38rpx; font-weight: 700; color: $c-accent; }
		&-platform { font-size: 22rpx; color: $c-sub; text-decoration: line-through; }
		&-meta { margin: 12rpx 0 20rpx; display: flex; flex-wrap: wrap; gap: 8rpx; }
		&-chip {
			padding: 2rpx 12rpx;
			font-size: 20rpx;
			color: $c-success;
			background: #E9FBEF;
			border-radius: 12rpx;

			&.save { color: #F2721E; background: #FFF1E8; }
		}
		&-btn {
			@include btn-reset;
			margin-top: auto;
			height: 60rpx; line-height: 60rpx;
			font-size: 24rpx; font-weight: 600; color: $c-primary;
			background: $c-primary-soft;
			border-radius: 30rpx;

			&::after { border: none; }
		}
	}

	.store {
		margin-top: 40rpx;
		padding: 32rpx 28rpx 28rpx;
		@include card;

		&-head { display: flex; align-items: center; }
		&-bead { margin-right: 12rpx; @include bead; }
		&-name { font-size: 32rpx; font-weight: 700; color: $c-title; }

		&-row {
			margin-top: 20rpx;
			display: flex;
			align-items: center;
			gap: 16rpx;
		}
		&-icon {
			flex-shrink: 0;
			width: 52rpx; height: 52rpx;
			display: flex; align-items: center; justify-content: center;
			background: $c-primary-soft;
			border-radius: 50%;
		}
		&-text { flex: 1; min-width: 0; font-size: 26rpx; line-height: 38rpx; color: $c-text; }
		&-phone { color: $c-primary; }

		&-actions { margin-top: 32rpx; display: flex; gap: 20rpx; }
	}

	.btn {
		@include btn-reset;
		flex: 1;
		height: 84rpx;
		line-height: 84rpx;
		font-size: 28rpx;
		font-weight: 600;
		border-radius: 42rpx;

		&::after { border: none; }
		&-ghost {
			color: $c-primary;
			background: $c-primary-soft;
		}
		&-primary {
			color: #fff;
			background: $grad-primary;
			box-shadow: 0 10rpx 22rpx rgba(0, 122, 255, .24);
		}
	}

	.footer-space { height: 40rpx; }
</style>
