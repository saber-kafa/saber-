<template>
  <div>
    <div class="page-card">
      <div class="page-title"><el-icon><House /></el-icon>寝室管理</div>

      <el-form :inline="true" :model="query" class="search-bar">
        <el-form-item label="公寓">
          <el-select v-model="query.apartmentId" placeholder="全部公寓" clearable style="width: 200px">
            <el-option
              v-for="a in apartmentOptions"
              :key="a.id"
              :label="`${a.apartmentNo} ${a.name}`"
              :value="a.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="寝室号">
          <el-input v-model="query.roomNo" placeholder="如 101" clearable style="width: 120px" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px">
            <el-option label="可用" value="可用" />
            <el-option label="维修" value="维修" />
            <el-option label="停用" value="停用" />
          </el-select>
        </el-form-item>
        <el-form-item label="有空床">
          <el-switch v-model="query.hasFreeBed" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">查询</el-button>
          <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
          <el-button type="success" :icon="Plus" @click="openCreate">新增寝室</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="rows" border stripe>
        <el-table-column label="寝室" width="150">
          <template #default="{ row }">
            <strong>{{ row.apartmentNo }}-{{ row.roomNo }}</strong>
          </template>
        </el-table-column>
        <el-table-column prop="apartmentName" label="所属公寓" min-width="180" show-overflow-tooltip />
        <el-table-column prop="genderType" label="性别" width="80" align="center" />
        <el-table-column prop="floorNo" label="楼层" width="70" align="center" />
        <el-table-column prop="capacity" label="可住" width="70" align="center" />
        <el-table-column prop="occupiedCount" label="已住" width="70" align="center" />
        <el-table-column label="空床" width="80" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.freeCount > 0 ? 'success' : 'info'">{{ row.freeCount }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="住宿费用" width="110" align="right">
          <template #default="{ row }">{{ Number(row.fee).toFixed(2) }} 元</template>
        </el-table-column>
        <el-table-column prop="phone" label="寝室电话" width="140" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === '可用' ? 'success' : row.status === '维修' ? 'warning' : 'info'">
              {{ row.status }}
            </el-tag>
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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑寝室' : '新增寝室'" width="540px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="所属公寓" prop="apartmentId">
          <el-select v-model="form.apartmentId" placeholder="请选择公寓" style="width: 100%">
            <el-option
              v-for="a in apartmentOptions"
              :key="a.id"
              :label="`${a.apartmentNo} ${a.name}（${a.genderType}）`"
              :value="a.id"
            />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="寝室号" prop="roomNo">
              <el-input v-model="form.roomNo" placeholder="如 101" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层" prop="floorNo">
              <el-input-number v-model="form.floorNo" :min="1" :max="60" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="可住人数" prop="capacity">
              <el-input-number v-model="form.capacity" :min="1" :max="20" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="住宿费用" prop="fee">
              <el-input-number v-model="form.fee" :min="0" :precision="2" :step="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="寝室电话">
              <el-input v-model="form.phone" placeholder="可选" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option label="可用" value="可用" />
                <el-option label="维修" value="维修" />
                <el-option label="停用" value="停用" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert
          type="info"
          :closable="false"
          title="可住人数不能小于当前已住人数；修改住宿费用会自动写入 room_fee_log（数据库触发器）。"
        />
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
import { House, Plus, Refresh, Search } from '@element-plus/icons-vue'
import { getApartmentOptions } from '@/api/apartment'
import { createRoom, deleteRoom, getRooms, updateRoom } from '@/api/room'

const loading = ref(false)
const submitting = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const apartmentOptions = ref([])

const query = reactive({ apartmentId: null, roomNo: '', status: '', hasFreeBed: false })

const dialogVisible = ref(false)
const formRef = ref(null)
const form = reactive({
  id: null,
  apartmentId: null,
  roomNo: '',
  floorNo: 1,
  capacity: 4,
  fee: 1200,
  phone: '',
  status: '可用'
})

const rules = {
  apartmentId: [{ required: true, message: '请选择所属公寓', trigger: 'change' }],
  roomNo: [{ required: true, message: '请输入寝室号', trigger: 'blur' }],
  floorNo: [{ required: true, message: '请输入楼层', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入可住人数', trigger: 'blur' }],
  fee: [{ required: true, message: '请输入住宿费用', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const data = await getRooms({
      page: page.value,
      size: size.value,
      apartmentId: query.apartmentId || undefined,
      roomNo: query.roomNo || undefined,
      status: query.status || undefined,
      hasFreeBed: query.hasFreeBed || undefined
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
  query.apartmentId = null
  query.roomNo = ''
  query.status = ''
  query.hasFreeBed = false
  page.value = 1
  load()
}

function openCreate() {
  form.id = null
  form.apartmentId = apartmentOptions.value[0]?.id || null
  form.roomNo = ''
  form.floorNo = 1
  form.capacity = 4
  form.fee = 1200
  form.phone = ''
  form.status = '可用'
  dialogVisible.value = true
}

function openEdit(row) {
  form.id = row.id
  form.apartmentId = row.apartmentId
  form.roomNo = row.roomNo
  form.floorNo = row.floorNo
  form.capacity = row.capacity
  form.fee = Number(row.fee)
  form.phone = row.phone || ''
  form.status = row.status
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      apartmentId: form.apartmentId,
      roomNo: form.roomNo,
      floorNo: form.floorNo,
      capacity: form.capacity,
      fee: form.fee,
      phone: form.phone,
      status: form.status
    }
    if (form.id) {
      await updateRoom(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createRoom(payload)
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
      `确定删除寝室「${row.apartmentNo}-${row.roomNo}」吗？`,
      '删除确认',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  try {
    await deleteRoom(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch (e) {
    /* ignore */
  }
}

onMounted(async () => {
  try {
    apartmentOptions.value = (await getApartmentOptions()) || []
  } catch (e) {
    /* ignore */
  }
  await load()
})
</script>
