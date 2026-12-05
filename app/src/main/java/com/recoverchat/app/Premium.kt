package com.recoverchat.app
import android.app.Activity
import androidx.compose.runtime.*
import com.android.billingclient.api.*

/** Store integration requires an active Play Console product and a signed Play-distributed build. */
class Premium(private val activity:Activity) {
    companion object { const val PRODUCT="recoverchat_remove_ads"; const val CONFIGURED=false }
    var owned by mutableStateOf(false);private set
    var status by mutableStateOf("Play product not configured");private set
    var price by mutableStateOf("");private set
    private var details:ProductDetails?=null
    private val client by lazy {
        BillingClient.newBuilder(activity).setListener{r,purchases->
            if(r.responseCode==BillingClient.BillingResponseCode.OK) purchases?.forEach{accept(it)}
        }.enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build()
    }
    fun connect(){
        if(!CONFIGURED) return
        if(client.isReady){restore();load();return}
        client.startConnection(object:BillingClientStateListener{
            override fun onBillingSetupFinished(r:BillingResult){if(r.responseCode==BillingClient.BillingResponseCode.OK){restore();load()}else status=r.debugMessage}
            override fun onBillingServiceDisconnected(){status="Play Billing disconnected"}
        })
    }
    private fun load(){
        val product=QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT).setProductType(BillingClient.ProductType.INAPP).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()){r,result->
            details=result.productDetailsList.firstOrNull()
            price=details?.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty()
            status=if(details!=null) "Available" else r.debugMessage.ifBlank{"Product unavailable"}
        }
    }
    fun buy(){
        if(!CONFIGURED)return
        val d=details?:return
        val builder=BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        d.oneTimePurchaseOfferDetails?.offerToken?.takeIf{it.isNotBlank()}?.let{builder.setOfferToken(it)}
        client.launchBillingFlow(activity,BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(builder.build())).build())
    }
    fun restore(){
        if(!CONFIGURED||!client.isReady)return
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()){r,items->
            if(r.responseCode==BillingClient.BillingResponseCode.OK){owned=false;items.forEach{accept(it)}}
        }
    }
    private fun accept(p:Purchase){
        if(PRODUCT !in p.products||p.purchaseState!=Purchase.PurchaseState.PURCHASED)return
        // Production enablement requires independent purchase verification; disabled by default.
        if(!CONFIGURED)return
        if(p.isAcknowledged){owned=true;return}
        client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()){r->if(r.responseCode==BillingClient.BillingResponseCode.OK)owned=true}
    }
    fun close(){if(CONFIGURED)client.endConnection()}
}
