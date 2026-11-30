import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Plus } from 'lucide-react'
import ProductList from './ProductList'
import CreateProduct from './CreateProduct'
import Tabs from '../../components/common/Tabs'

export default function ProductsPage() {
  const [tab, setTab] = useState('list')
  const navigate = useNavigate()
  return <main className="page-content">
    <div className="page-heading-row"><div><div className="eyebrow">CATALOGUE / 01</div><h1 className="page-heading">Products<span>.</span></h1><p className="page-subtitle">A closer look at your product catalog.</p></div>
      <button className="btn btn-primary" onClick={() => setTab('create')}><Plus size={15}/> New product</button></div>
    <Tabs tabs={[{id:'list',label:'All products'},{id:'create',label:'Create product'}]} activeTab={tab} onChange={setTab}/>
    {tab === 'list' ? <ProductList/> : <CreateProduct onCreated={() => { setTab('list'); navigate('/products') }}/ >}
  </main>
}
