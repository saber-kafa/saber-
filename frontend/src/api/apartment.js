import request from './request'

export const getApartments = (params) => request.get('/apartments', { params })
export const getApartmentOptions = () => request.get('/apartments/options')
export const getApartment = (id) => request.get(`/apartments/${id}`)
export const createApartment = (data) => request.post('/apartments', data)
export const updateApartment = (id, data) => request.put(`/apartments/${id}`, data)
export const deleteApartment = (id) => request.delete(`/apartments/${id}`)
