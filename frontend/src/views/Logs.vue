<template>
  <div>
    <div class="page-card">
      <div class="page-title"><el-icon><Document /></el-icon>操作日志</div>

      <el-form :inline="true" :model="query" class="search-bar">
        <el-form-item label="操作人">
          <el-input v-model="query.username" placeholder="登录账号" clearable style="width: 140px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="动作">
          <el-input v-model="query.action" placeholder="如 分配" clearable style="width: 140px" />
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="日志内容" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 260px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="操作人" width="120" />
        <el-table-column prop="action" label="动作" width="140">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.action }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="targetType" label="对象类型" width="120" />
        <el-table-column prop="targetId" label="对象ID" width="90" align="center" />
        <el-table-column prop="detail" label="详情" min-width="320" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="操作时间" width="170" />
      </el-table>

      <div class="table-footer">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Document, Refresh, Search } from '@element-plus/icons-vue'
import { getLogs } from '@/api/log'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const dateRange = ref([])

const query = reactive({ username: '', action: '', keyword: '' })

async function load() {
  loading.value = true
  try {
    const data = await getLogs({
      page: page.value,
      size: size.value,
      username: query.username || undefined,
      action: query.action || undefined,
      keyword: query.keyword || undefined,
      startDate: dateRange.value?.[0] || undefined,
      endDate: dateRange.value?.[1] || undefined
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function resetQuery() {
  query.username = ''
  query.action = ''
  query.keyword = ''
  dateRange.value = []
  page.value = 1
  load()
}

onMounted(load)
</script>
