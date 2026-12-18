// 一次性把页面 / 数据里的粉紫色统一为蓝色系
// 只对当前 beanApp 工程目录执行，不递归
const fs = require('fs');
const path = require('path');

// 颜色映射：键=原色，值=新色；按 hex 不分大小写匹配
const COLOR_MAP = {
	// 主色系（粉 → 蓝）
	'#FF7EA5': '#007AFF', // 主色
	'#FF9A9E': '#4DA3FF', // 渐变起点
	'#FECFEF': '#D6E8FF', // 渐变终点
	'#FFE4EC': '#E1EFFF', // 徽章浅底
	'#FFF6F8': '#F0F6FF', // 选中浅底
	'#FF4D6D': '#0066E6', // 强强调（收藏/核销码）
	// 紫色
	'#A18CD1': '#2D6CDF',
	'#FBC2EB': '#6BB6FF',
	// 绿色
	'#84FAB0': '#66B5FF',
	'#43CEA2': '#4DA3FF',
	// 暖色/棕色/黄
	'#FAD0C4': '#B8D9FF',
	'#FDC830': '#4DA3FF',
	'#FCEABB': '#C7DDFF',
	'#D8B4A6': '#B8C5DB',
	'#F3E0D5': '#E6EEFB',
	'#FDFCF7': '#EAF3FF',
	'#E8D5B7': '#B8C5DB',
	'#F8B500': '#4DA3FF',
	'#F37335': '#0066E6',
	'#FFB199': '#B8D9FF',
	'#FF0844': '#0066E6',
	// 深色
	'#2C3E50': '#0F2A50',
	'#4CA1AF': '#4DA3FF',
	'#232526': '#0E1A30',
	'#414345': '#2A3548',
	'#0F2027': '#08172A',
	'#2C5364': '#1A3C7A',
	'#185A9D': '#1A3C7A',
	'#3A1C71': '#0A1F4F',
	'#D76D77': '#0066E6',
	// 已经是浅蓝的，仅轻调
	'#A1C4FD': '#A1C4FD',
	'#C2E9FB': '#D6E8FF'
};

const targets = [
	'pages/index/index.vue',
	'pages/booking/booking.vue',
	'pages/bounty/bounty.vue',
	'pages/mine/mine.vue',
	'common/data.js'
];

const root = path.resolve(__dirname, '..');
let total = 0;
for (const rel of targets) {
	const file = path.join(root, rel);
	if (!fs.existsSync(file)) { console.log('skip', rel); continue; }
	let text = fs.readFileSync(file, 'utf8');
	let count = 0;
	// 按长度倒序避免前缀冲突（虽然 hex 等长，但稳）
	const entries = Object.entries(COLOR_MAP).sort((a, b) => b[0].length - a[0].length);
	for (const [from, to] of entries) {
		if (from === to) continue;
		// 不区分大小写替换，统一输出小写
		const re = new RegExp(from.replace(/#/g, '\\#'), 'gi');
		const m = text.match(re);
		if (m) {
			count += m.length;
			text = text.replace(re, to);
		}
	}
	if (count > 0) {
		fs.writeFileSync(file, text, 'utf8');
		console.log(`  ${rel}: 替换 ${count} 处`);
		total += count;
	} else {
		console.log(`  ${rel}: 无变化`);
	}
}
console.log('合计：', total, '处');
