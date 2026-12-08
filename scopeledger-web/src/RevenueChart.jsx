import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { inr } from './ui'

const monthLabel = month => new Intl.DateTimeFormat('en-IN', { month: 'short', timeZone: 'UTC' })
  .format(new Date(`${month}-01`))
const compact = new Intl.NumberFormat('en-IN', { notation: 'compact' })

export default function RevenueChart({ series }) {
  return <ResponsiveContainer width="100%" height="100%">
    <BarChart data={series} margin={{ top: 12, right: 10, left: 8, bottom: 2 }}>
      <CartesianGrid stroke="#e9eeea" vertical={false} />
      <XAxis dataKey="month" tickFormatter={monthLabel} tickLine={false} axisLine={false} />
      <YAxis width={76} tickFormatter={compact.format} tickLine={false} axisLine={false} />
      <Tooltip formatter={inr} labelFormatter={monthLabel} />
      <Legend />
      <Bar dataKey="revenue" name="Revenue" fill="#23765b" radius={[5, 5, 0, 0]} />
      <Bar dataKey="pending" name="Pending" fill="#b4d9a9" radius={[5, 5, 0, 0]} />
    </BarChart>
  </ResponsiveContainer>
}