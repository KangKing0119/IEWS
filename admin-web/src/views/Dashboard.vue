<template>
  <div class="dashboard">
    <!-- 用户概览 -->
    <el-row :gutter="20">
      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #409EFF">
              <el-icon size="30"><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ userStats.totalUsers }}</div>
              <div class="stat-label">总用户数</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #67C23A">
              <el-icon size="30"><TrendCharts /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ userStats.todayNew }}</div>
              <div class="stat-label">今日新增</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #E6A23C">
              <el-icon size="30"><Calendar /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ userStats.last7DaysNew }}</div>
              <div class="stat-label">近7天新增</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background: #F56C6C">
              <el-icon size="30"><Refresh /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ lastUpdatedText }}</div>
              <div class="stat-label">数据更新时间</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 用户增长趋势 -->
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>用户增长趋势（近30天：日新增）</span>
            </div>
          </template>
          <div ref="userChartRef" style="height: 340px"></div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card class="insight-card">
          <template #header>
            <span>增长解读</span>
          </template>
          <div class="insight">
            <div class="insight-item">
              <div class="insight-title">昨日新增</div>
              <div class="insight-value">{{ userStats.yesterdayNew }}</div>
            </div>
            <div class="insight-item">
              <div class="insight-title">7日均值</div>
              <div class="insight-value">{{ userStats.last7DaysAvg }}</div>
            </div>
            <div class="insight-item">
              <div class="insight-title">近7天峰值日</div>
              <div class="insight-value">{{ userStats.peakDay || '-' }}（{{ userStats.peakValue }}）</div>
            </div>
            <div class="insight-tip" v-if="userStats.lowGrowthHint">
              {{ userStats.lowGrowthHint }}
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 服务器性能监控 -->
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>服务器性能监控</span>
            </div>
          </template>

          <el-row :gutter="20">
            <el-col :span="6">
              <div class="metric">
                <div class="metric-title">CPU 使用率</div>
                <div class="metric-value">{{ server.cpuUsagePercent.toFixed(2) }}%</div>
                <el-progress :percentage="toPercent(server.cpuUsagePercent)" :status="levelStatus(server.cpuUsagePercent, [70, 85])" />
              </div>
            </el-col>

            <el-col :span="6">
              <div class="metric">
                <div class="metric-title">内存使用率</div>
                <div class="metric-value">{{ server.memUsagePercent.toFixed(2) }}%</div>
                <div class="metric-sub">{{ formatBytes(server.memUsed) }} / {{ formatBytes(server.memTotal) }}</div>
                <el-progress :percentage="toPercent(server.memUsagePercent)" :status="levelStatus(server.memUsagePercent, [70, 85])" />
              </div>
            </el-col>

            <el-col :span="6">
              <div class="metric">
                <div class="metric-title">磁盘（/）使用率</div>
                <div class="metric-value">{{ server.diskUsagePercent.toFixed(2) }}%</div>
                <div class="metric-sub">{{ formatBytes(server.diskUsed) }} / {{ formatBytes(server.diskTotal) }}</div>
                <el-progress :percentage="toPercent(server.diskUsagePercent)" :status="levelStatus(server.diskUsagePercent, [75, 90])" />
              </div>
            </el-col>

            <el-col :span="6">
              <div class="metric">
                <div class="metric-title">Load Average</div>
                <div class="metric-value">{{ server.load1.toFixed(2) }} / {{ server.load5.toFixed(2) }} / {{ server.load15.toFixed(2) }}</div>
                <div class="metric-sub">Uptime：{{ formatUptime(server.uptimeSeconds) }}</div>
              </div>
            </el-col>
          </el-row>

          <el-divider />

          <el-row :gutter="20">
            <el-col :span="12">
              <el-card shadow="never" class="inner-card">
                <template #header>
                  <span>网络速率</span>
                </template>
                <div class="net">
                  <div class="net-item">
                    <div class="net-label">下行 RX</div>
                    <div class="net-value">{{ formatRate(server.netRxBytesPerSec) }}</div>
                  </div>
                  <div class="net-item">
                    <div class="net-label">上行 TX</div>
                    <div class="net-value">{{ formatRate(server.netTxBytesPerSec) }}</div>
                  </div>
                </div>
              </el-card>
            </el-col>

            <el-col :span="12">
              <el-card shadow="never" class="inner-card">
                <template #header>
                  <span>inode（/）</span>
                </template>
                <div v-if="server.inodeTotal > 0">
                  <div class="metric-value">{{ server.inodeUsagePercent.toFixed(2) }}%</div>
                  <div class="metric-sub">{{ server.inodeUsed }} / {{ server.inodeTotal }}</div>
                  <el-progress :percentage="toPercent(server.inodeUsagePercent)" :status="levelStatus(server.inodeUsagePercent, [75, 90])" />
                </div>
                <div v-else class="metric-sub">当前环境无法获取 inode 指标（不影响其它监控）</div>
              </el-card>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, computed } from 'vue'
import { getDashboardStats, getServerMetrics } from '@/api/dashboard'
import * as echarts from 'echarts'
import { User, TrendCharts, Calendar, Refresh } from '@element-plus/icons-vue'

const userChartRef = ref(null)
let userChartInstance = null

const userStats = ref({
  totalUsers: 0,
  // 后端返回：userGrowthData(近30天按天新增)
  userGrowthData: {},

  // 前端推导
  todayNew: 0,
  yesterdayNew: 0,
  last7DaysNew: 0,
  last7DaysAvg: 0,
  peakDay: '',
  peakValue: 0,
  lowGrowthHint: ''
})

const server = ref({
  timestamp: 0,
  cpuUsagePercent: 0,
  load1: 0,
  load5: 0,
  load15: 0,
  memTotal: 0,
  memAvailable: 0,
  memUsed: 0,
  memUsagePercent: 0,
  swapTotal: 0,
  swapFree: 0,
  swapUsed: 0,
  diskTotal: 0,
  diskFree: 0,
  diskUsed: 0,
  diskUsagePercent: 0,
  inodeTotal: -1,
  inodeFree: -1,
  inodeUsed: -1,
  inodeUsagePercent: 0,
  netRxBytesPerSec: 0,
  netTxBytesPerSec: 0,
  uptimeSeconds: 0
})

const nowTs = ref(Date.now())

const lastUpdatedText = computed(() => {
  const d = new Date(nowTs.value)
  const hh = String(d.getHours()).padStart(2, '0')
  const mm = String(d.getMinutes()).padStart(2, '0')
  const ss = String(d.getSeconds()).padStart(2, '0')
  return `${hh}:${mm}:${ss}`
})

const deriveUserStats = () => {
  const growth = userStats.value.userGrowthData || {}
  const dates = Object.keys(growth)
  const values = Object.values(growth)

  const n = values.length
  const todayNew = n >= 1 ? (values[n - 1] || 0) : 0
  const yesterdayNew = n >= 2 ? (values[n - 2] || 0) : 0

  const last7 = values.slice(Math.max(0, n - 7))
  const last7Sum = last7.reduce((a, b) => a + (b || 0), 0)
  const last7Avg = last7.length ? last7Sum / last7.length : 0

  // 峰值
  let peakIdx = -1
  let peakVal = -1
  values.forEach((v, idx) => {
    const val = v || 0
    if (val > peakVal) {
      peakVal = val
      peakIdx = idx
    }
  })

  const peakDay = peakIdx >= 0 ? dates[peakIdx] : ''

  // 简单低增长提示：连续3天低于7日均值的 60%
  let lowHint = ''
  const threshold = last7Avg * 0.6
  if (n >= 3 && last7Avg > 0) {
    const last3 = values.slice(n - 3).map(v => v || 0)
    if (last3.every(v => v < threshold)) {
      lowHint = `提示：最近3天新增偏低（低于近7天均值的60%），建议检查拉新渠道/活动效果。`
    }
  }

  userStats.value.todayNew = todayNew
  userStats.value.yesterdayNew = yesterdayNew
  userStats.value.last7DaysNew = last7Sum
  userStats.value.last7DaysAvg = Math.round(last7Avg * 10) / 10
  userStats.value.peakDay = peakDay
  userStats.value.peakValue = peakVal < 0 ? 0 : peakVal
  userStats.value.lowGrowthHint = lowHint
}

const renderUserChart = () => {
  if (!userChartRef.value) return
  if (!userChartInstance) {
    userChartInstance = echarts.init(userChartRef.value)
    window.addEventListener('resize', () => userChartInstance && userChartInstance.resize())
  }

  const growth = userStats.value.userGrowthData || {}
  const dates = Object.keys(growth)
  const values = Object.values(growth)

  // 7日移动平均
  const ma7 = values.map((_, idx) => {
    const start = Math.max(0, idx - 6)
    const slice = values.slice(start, idx + 1)
    const sum = slice.reduce((a, b) => a + (b || 0), 0)
    return slice.length ? +(sum / slice.length).toFixed(2) : 0
  })

  userChartInstance.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 30, bottom: 40 },
    xAxis: {
      type: 'category',
      data: dates,
      axisLabel: { interval: 4 }
    },
    yAxis: { type: 'value' },
    series: [
      {
        name: '日新增',
        data: values,
        type: 'line',
        smooth: true,
        itemStyle: { color: '#409EFF' },
        areaStyle: { opacity: 0.08 }
      },
      {
        name: '7日均线',
        data: ma7,
        type: 'line',
        smooth: true,
        symbol: 'none',
        lineStyle: { width: 2, type: 'dashed' },
        itemStyle: { color: '#67C23A' }
      }
    ]
  })
}

const loadUserData = async () => {
  const res = await getDashboardStats()
  // 你的后端返回结构：{ code, data }
  const data = res.data
  userStats.value.totalUsers = data.totalUsers || 0
  userStats.value.userGrowthData = data.userGrowthData || {}

  deriveUserStats()
  renderUserChart()
}

const loadServerData = async () => {
  const res = await getServerMetrics()
  server.value = res.data || server.value
}

let timer = null

const startPolling = () => {
  // 首次立即拉取
  loadServerData()
  // 1000ms：近似实时；如果你服务器压力较大可以改成 2000/3000ms
  timer = setInterval(() => {
    // 驾驶舱“数据更新时间”动态显示本地当前时间（HH:mm:ss）
    nowTs.value = Date.now()
    loadServerData()
  }, 1000)
}

onMounted(async () => {
  await loadUserData()
  startPolling()
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  timer = null
  if (userChartInstance) {
    userChartInstance.dispose()
    userChartInstance = null
  }
})

const toPercent = (v) => {
  // Element Plus progress 需要 0-100
  if (Number.isNaN(v) || v === null || v === undefined) return 0
  return Math.max(0, Math.min(100, Math.round(v)))
}

const levelStatus = (v, thresholds = [70, 85]) => {
  const [warn, danger] = thresholds
  if (v >= danger) return 'exception'
  if (v >= warn) return 'warning'
  return 'success'
}

const formatBytes = (bytes) => {
  const b = bytes || 0
  if (b < 1024) return `${b} B`
  const kb = b / 1024
  if (kb < 1024) return `${kb.toFixed(1)} KB`
  const mb = kb / 1024
  if (mb < 1024) return `${mb.toFixed(1)} MB`
  const gb = mb / 1024
  if (gb < 1024) return `${gb.toFixed(2)} GB`
  const tb = gb / 1024
  return `${tb.toFixed(2)} TB`
}

const formatRate = (bytesPerSec) => {
  return `${formatBytes(bytesPerSec)}/s`
}

const formatUptime = (sec) => {
  const s = Math.max(0, sec || 0)
  const d = Math.floor(s / 86400)
  const h = Math.floor((s % 86400) / 3600)
  const m = Math.floor((s % 3600) / 60)
  if (d > 0) return `${d}天 ${h}小时 ${m}分钟`
  if (h > 0) return `${h}小时 ${m}分钟`
  return `${m}分钟`
}
</script>

<style scoped>
.dashboard {
  padding: 10px;
}

.stat-card {
  cursor: default;
  transition: transform 0.3s;
}

.stat-card:hover {
  transform: translateY(-4px);
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 18px;
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  line-height: 1.1;
}

.stat-label {
  font-size: 13px;
  color: #999;
  margin-top: 6px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.insight-card {
  height: 100%;
}

.insight {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 340px; /* 与左侧图表高度对齐 */
  box-sizing: border-box;
}

.insight-item {
  padding: 10px 12px;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  background: #fafafa;
}

.insight-title {
  font-size: 12px;
  color: #666;
}

.insight-value {
  margin-top: 6px;
  font-size: 18px;
  font-weight: 700;
  color: #222;
}

.insight-tip {
  padding: 10px 12px;
  border-radius: 10px;
  background: #fff7e6;
  color: #8a5a00;
  border: 1px solid #ffe7ba;
  font-size: 13px;
  line-height: 1.5;
}

/* 让提示块始终贴底，避免上面空一大片或溢出 */
.insight-tip {
  margin-top: auto;
}

.metric {
  padding: 6px 2px;
}

.metric-title {
  font-size: 13px;
  color: #666;
}

.metric-value {
  margin-top: 6px;
  font-size: 18px;
  font-weight: 700;
  color: #222;
}

.metric-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #999;
}

.inner-card {
  border: 1px solid #f1f1f1;
}

.net {
  display: flex;
  justify-content: space-between;
  gap: 16px;
}

.net-item {
  flex: 1;
  padding: 10px 12px;
  background: #fafafa;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
}

.net-label {
  font-size: 12px;
  color: #666;
}

.net-value {
  margin-top: 8px;
  font-size: 18px;
  font-weight: 700;
}
</style>
