package com.example.data.repository

import com.example.data.db.BillingDao
import com.example.data.db.InvoiceEntity
import com.example.data.db.InvoiceItemEntity
import com.example.data.db.InvoiceWithItems
import com.example.data.db.PartEntity
import kotlinx.coroutines.flow.Flow

class BillingRepository(private val billingDao: BillingDao) {

    val allParts: Flow<List<PartEntity>> = billingDao.getAllParts()
    val allInvoices: Flow<List<InvoiceWithItems>> = billingDao.getAllInvoicesWithItems()

    suspend fun saveInvoice(invoice: InvoiceEntity, items: List<InvoiceItemEntity>): Long {
        return billingDao.saveFullInvoice(invoice, items)
    }

    suspend fun deleteInvoice(invoiceId: Long) {
        billingDao.deleteInvoiceItems(invoiceId)
        billingDao.deleteInvoice(invoiceId)
    }

    suspend fun addPart(part: PartEntity) {
        billingDao.insertPart(part)
    }

    suspend fun deletePart(partId: Int) {
        billingDao.deletePart(partId)
    }
}
