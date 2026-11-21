<template>
  <div>
    <div class="page-card">
      <div class="page-title"><el-icon><OfficeBuilding /></el-icon>公寓楼管理</div>

      <el-form :inline="true" :model="query" class="search-bar">
        <el-form-item label="楼号">
          <el-input v-model="query.apartmentNo" placeholder="如 A1" clearable style="width: 120px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="query.name" placeholder="公寓名称" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="性别类型">
          <el-select v-model="query.genderType" placeholder="全部" clearable style="width: 110px">
            <el-option label="男" value="男" />
            <el-option label="女" value="女" />
            <el-option label="混合" value="混合" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px">
            <el-option label="正常" value="正常" />
            <el-option label="停用" value="停用" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
          <el-button type="success" :icon="Plus" @click="openCreate">新增公寓楼</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column prop="apartmentNo" label="楼号" width="90" />
        <el-table-column prop="name" label="公寓名称" min-width="200" />
        <el-table-column label="性别类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.genderType === '男' ? 'primary' : row.genderType === '女' ? 'danger' : 'warning'">
              {{ row.genderType }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="floors" label="楼层数" width="90" align="center" />
        <el-table-column prop="roomCount" label="寝室数" width="90" align="center" />
        <el-table-column prop="totalBeds" label="总床位" width="90" align="center" />
        <el-table-column prop="occupiedBeds" label="已住" width="80" align="center" />
        <el-table-column prop="address" label="地址" min-width="160" show-overflow-tooltip />
        <el-table-column prop="openDate" label="启用时间" width="120" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === '正常' ? 'success' : 'info'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑公寓楼' : '新增公寓楼'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="公寓楼号" prop="apartmentNo">
              <el-input v-model="form.apartmentNo" placeholder="如 A1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="公寓名称" prop="name">
              <el-input v-model="form.name" placeholder="如 1号公寓楼" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层数" prop="floors">
              <el-input-number v-model="form.floors" :min="1" :max="60" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别类型" prop="genderType">
              <el-select v-model="form.genderType" style="width: 100%">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
                <el-option label="混合" value="混合" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="启用时间">
              <el-date-picker
                v-model="form.openDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option label="正常" value="正常" />
                <el-option label="停用" value="停用" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="地址">
              <el-input v-model="form.address" placeholder="如 校园东区 1 号" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { OfficeBuilding, Plus, Refresh, Search } from '@element-plus/icons-vue'
import {
  createApartment,
  deleteApartment,
  getApartments,
  updateApartment
} from '@/api/apartment'

const loading = ref(false)
const submitting = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const query = reactive({ apartmentNo: '', name: '', genderType: '', status: '' })

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  apartmentNo: '',
  name: '',
  floors: 6,
  genderType: '男',
  openDate: '',
  address: '',
  status: '正常'
})

const rules = {
  apartmentNo: [{ required: true, message: '请输入公寓楼号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入公寓名称', trigger: 'blur' }],
  floors: [{ required: true, message: '请输入楼层数', trigger: 'blur' }],
  genderType: [{ required: true, message: '请选择性别类型', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const data = await getApartments({
      page: page.value,
      size: size.value,
      apartmentNo: query.apartmentNo || undefined,
      name: query.name || undefined,
      genderType: query.genderType || undefined,
      status: query.status || undefined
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
  query.apartmentNo = ''
  query.name = ''
  query.genderType = ''
  query.status = ''
  page.value = 1
  load()
}

function openCreate() {
  form.id = null
  form.apartmentNo = ''
  form.name = ''
  form.floors = 6
  form.genderType = '男'
  form.openDate = ''
  form.address = ''
  form.status = '正常'
  dialogVisible.value = true
}

function openEdit(row) {
  form.id = row.id
  form.apartmentNo = row.apartmentNo
  form.name = row.name
  form.floors = row.floors
  form.genderType = row.genderType
  form.openDate = row.openDate || ''
  form.address = row.address || ''
  form.status = row.status
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      apartmentNo: form.apartmentNo,
      name: form.name,
      floors: form.floors,
      genderType: form.genderType,
      openDate: form.openDate || null,
      address: form.address,
      status: form.status
    }
    if (form.id) {
      await updateApartment(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createApartment(payload)
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    await load()
  } catch (e) {
    /* ignore */
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除公寓楼「${row.apartmentNo} ${row.name}」吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteApartment(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch (e) {
    /* ignore */
  }
}

onMounted(load)
</script>
