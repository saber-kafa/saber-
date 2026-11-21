import request from './request'

export const getSummary = () => request.get('/dashboard/summary')
export const getOccupancyByApartment = () => request.get('/dashboard/occupancy-by-apartment')
export const getGenderDistribution = () => request.get('/dashboard/gender-distribution')
export const getEthnicityDistribution = () => request.get('/dashboard/ethnicity-distribution')
