<template>
  <div v-loading="loading">
    <el-row :gutter="14">
      <el-col v-for="card in cards" :key="card.label" :xs="12" :sm="8" :md="4">
        <div class="stat-card" :style="{ background: card.bg, marginBottom: '14px' }">
          <div class="label">{{ card.label }}</div>
          <div class="value">
            {{ card.value }}<span class="unit">{{ card.unit }}</span>
          </div>
          <el-icon class="icon"><component :is="card.icon" /></el-icon>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="14">
      <el-col :xs="24" :md="14">
        <div class="page-card">
          <div class="flex-between mb-10">
            <h3 style="margin: 0">各公寓入住率</h3>
            <el-tag type="info" effect="plain" size="small">单位：%</el-tag>
          </div>
          <div ref="barRef" style="height: 340px"></div>
        </div>
      </el-col>
      <el-col :xs="24" :md="10">
        <div class="page-card">
          <div class="flex-between mb-10">
            <h3 style="margin: 0">男女入住分布</h3>
            <el-button size="small" :icon="Refresh" circle @click="load" />
          </div>
          <div ref="pieRef" style="height: 340px"></div>
        </div>
      </el-col>
    </el-row>

    <div class="page-card">
      <div class="flex-between mb-10">
        <h3 style="margin: 0">公寓楼床位使用明细</h3>
        <span class="muted">数据由数据库触发器实时维护</span>
      </div>
      <el-table :data="apartments" border stripe>
        <el-table-column prop="apartmentNo" label="楼号" width="90" />
        <el-table-column prop="apartmentName" label="公寓名称" min-width="180" />
        <el-table-column prop="genderType" label="性别类型" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.genderType === '男' ? 'primary' : row.genderType === '女' ? 'danger' : 'warning'">
              {{ row.genderType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="roomCount" label="寝室数" width="90" align="center" />
        <el-table-column prop="totalBeds" label="总床位" width="90" align="center" />
        <el-table-column prop="occupiedBeds" label="已住" width="80" align="center" />
        <el-table-column prop="freeBeds" label="空床" width="80" align="center" />
        <el-table-column label="入住率" min-width="180">
          <template #default="{ row }">
            <el-progress
              :percentage="Number(row.occupancyRate) || 0"
              :stroke-width="14"
              :color="progressColor(row.occupancyRate)"
            />
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Refresh } from '@element-plus/icons-vue'
import { getGenderDistribution, getOccupancyByApartment, getSummary } from '@/api/dashboard'

const loading = ref(false)
const summary = ref({})
const apartments = ref([])
const genderData = ref([])

const barRef = ref(null)
const pieRef = ref(null)
let barChart = null
let pieChart = null

const cards = computed(() => [
  { label: '公寓楼', value: summary.value.apartmentCount ?? 0, unit: '栋', bg: 'linear-gradient(135deg,#5b8def,#2f62d4)', icon: 'OfficeBuilding' },
  { label: '寝室', value: summary.value.roomCount ?? 0, unit: '间', bg: 'linear-gradient(135deg,#36cfc9,#0f9b9b)', icon: 'House' },
  { label: '总床位', value: summary.value.totalBeds ?? 0, unit: '个', bg: 'linear-gradient(135deg,#9254de,#6f42c1)', icon: 'Files' },
  { label: '已住床位', value: summary.value.occupiedBeds ?? 0, unit: '个', bg: 'linear-gradient(135deg,#ff9c6e,#fa541c)', icon: 'UserFilled' },
  { label: '空床位', value: summary.value.freeBeds ?? 0, unit: '个', bg: 'linear-gradient(135deg,#95de64,#52c41a)', icon: 'CircleCheck' },
  { label: '入住率', value: summary.value.occupancyRate ?? 0, unit: '%', bg: 'linear-gradient(135deg,#40a9ff,#0958d9)', icon: 'DataLine' }
])

function progressColor(rate) {
  const n = Number(rate) || 0
  if (n >= 90) return '#f56c6c'
  if (n >= 60) return '#e6a23c'
  return '#67c23a'
}

function renderBar() {
  if (!barRef.value) return
  if (!barChart) {
    barChart = echarts.init(barRef.value)
  }
  const names = apartments.value.map((a) => `${a.apartmentNo} ${a.apartmentName}`)
  const rates = apartments.value.map((a) => Number(a.occupancyRate) || 0)
  barChart.setOption(
    {
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (params) => {
          const idx = params[0].dataIndex
          const item = apartments.value[idx]
          return `<b>${item.apartmentNo} ${item.apartmentName}</b><br/>
            入住率：${item.occupancyRate}%<br/>
            已住/总床位：${item.occupiedBeds} / ${item.totalBeds}<br/>
            空床位：${item.freeBeds}`
        }
      },
      grid: { left: 50, right: 30, top: 30, bottom: 70 },
      xAxis: {
        type: 'category',
        data: names,
        axisLabel: { interval: 0, rotate: 18, fontSize: 11 }
      },
      yAxis: {
        type: 'value',
        name: '入住率(%)',
        max: 100,
        splitLine: { lineStyle: { type: 'dashed' } }
      },
      series: [
        {
          name: '入住率',
          type: 'bar',
          barWidth: '46%',
          data: rates,
          label: { show: true, position: 'top', formatter: '{c}%' },
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#69b1ff' },
              { offset: 1, color: '#0958d9' }
            ])
          }
        }
      ]
    },
    true
  )
}

function renderPie() {
  if (!pieRef.value) return
  if (!pieChart) {
    pieChart = echarts.init(pieRef.value)
  }
  const data = genderData.value.map((g) => ({ name: g.name, value: Number(g.value) || 0 }))
  pieChart.setOption(
    {
      tooltip: { trigger: 'item', formatter: '{b}：{c} 人（{d}%）' },
      legend: { bottom: 0, icon: 'circle' },
      series: [
        {
          name: '入住学生性别',
          type: 'pie',
          radius: ['42%', '66%'],
          center: ['50%', '45%'],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
          label: { formatter: '{b}\n{c} 人' },
          data:
            data.length > 0
              ? data
              : [{ name: '暂无入住数据', value: 0, itemStyle: { color: '#e4e7ed' } }],
          color: ['#409eff', '#f56c6c', '#67c23a', '#e6a23c']
        }
      ]
    },
    true
  )
}

function resize() {
  barChart?.resize()
  pieChart?.resize()
}

async function load() {
  loading.value = true
  try {
    const [s, occ, gender] = await Promise.all([
      getSummary(),
      getOccupancyByApartment(),
      getGenderDistribution()
    ])
    summary.value = s || {}
    apartments.value = occ || []
    genderData.value = gender || []
    await nextTick()
    renderBar()
    renderPie()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  window.addEventListener('resize', resize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resize)
  barChart?.dispose()
  pieChart?.dispose()
})
</script>
