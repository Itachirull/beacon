package app.beacon.vpn

import android.net.DnsResolver
import android.os.Build
import android.os.CancellationSignal
import android.system.ErrnoException
import app.beacon.log.AppJournal
import io.nekohasekai.libbox.ExchangeContext
import io.nekohasekai.libbox.LocalDNSTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.net.UnknownHostException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

object AndroidLocalDnsTransport : LocalDNSTransport {
    private const val TAG = "AndroidLocalDnsTransport"
    private const val RCODE_NXDOMAIN = 3

    override fun raw(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    override fun exchange(ctx: ExchangeContext, message: ByteArray) {
        val network = requireUnderlyingNetwork("exchange")
        AppJournal.info(TAG, "exchange raw=${message.size}B network=$network")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            error("raw DNS transport requires Android 10+")
        }
        runBlocking {
            suspendCoroutine { continuation ->
                val signal = CancellationSignal()
                ctx.onCancel(signal::cancel)
                val callback = object : DnsResolver.Callback<ByteArray> {
                    override fun onAnswer(answer: ByteArray, rcode: Int) {
                        AppJournal.info(TAG, "exchange answer bytes=${answer.size} rcode=$rcode")
                        if (rcode == 0) {
                            ctx.rawSuccess(answer)
                        } else {
                            ctx.errorCode(rcode)
                        }
                        continuation.resume(Unit)
                    }

                    override fun onError(error: DnsResolver.DnsException) {
                        val cause = error.cause
                        if (cause is ErrnoException) {
                            AppJournal.error(TAG, "exchange errno=${cause.errno}: ${cause.message}")
                            ctx.errnoCode(cause.errno)
                            continuation.resume(Unit)
                            return
                        }
                        AppJournal.error(TAG, "exchange failure: ${error.message ?: error.javaClass.name}")
                        continuation.resumeWithException(error)
                    }
                }
                DnsResolver.getInstance().rawQuery(
                    network,
                    message,
                    DnsResolver.FLAG_NO_RETRY,
                    Dispatchers.IO.asExecutor(),
                    signal,
                    callback,
                )
            }
        }
    }

    override fun lookup(ctx: ExchangeContext, network: String, domain: String) {
        val activeNetwork = requireUnderlyingNetwork("lookup:$domain/$network")
        AppJournal.info(TAG, "lookup network=$network domain=$domain active=$activeNetwork")
        runBlocking {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                suspendCoroutine { continuation ->
                    val signal = CancellationSignal()
                    ctx.onCancel(signal::cancel)
                    val callback = object : DnsResolver.Callback<Collection<InetAddress>> {
                        override fun onAnswer(answer: Collection<InetAddress>, rcode: Int) {
                            AppJournal.info(TAG, "lookup answer count=${answer.size} rcode=$rcode domain=$domain")
                            if (rcode == 0) {
                                ctx.success(answer.mapNotNull { it.hostAddress }.joinToString("\n"))
                            } else {
                                ctx.errorCode(rcode)
                            }
                            continuation.resume(Unit)
                        }

                        override fun onError(error: DnsResolver.DnsException) {
                            val cause = error.cause
                            if (cause is ErrnoException) {
                                AppJournal.error(TAG, "lookup errno=${cause.errno} domain=$domain: ${cause.message}")
                                ctx.errnoCode(cause.errno)
                                continuation.resume(Unit)
                                return
                            }
                            AppJournal.error(TAG, "lookup failure domain=$domain: ${error.message ?: error.javaClass.name}")
                            continuation.resumeWithException(error)
                        }
                    }
                    val type = when {
                        network.endsWith("4") -> DnsResolver.TYPE_A
                        network.endsWith("6") -> DnsResolver.TYPE_AAAA
                        else -> null
                    }
                    if (type != null) {
                        DnsResolver.getInstance().query(
                            activeNetwork,
                            domain,
                            type,
                            DnsResolver.FLAG_NO_RETRY,
                            Dispatchers.IO.asExecutor(),
                            signal,
                            callback,
                        )
                    } else {
                        DnsResolver.getInstance().query(
                            activeNetwork,
                            domain,
                            DnsResolver.FLAG_NO_RETRY,
                            Dispatchers.IO.asExecutor(),
                            signal,
                            callback,
                        )
                    }
                }
            } else {
                val answer = try {
                    activeNetwork.getAllByName(domain)
                } catch (_: UnknownHostException) {
                    AppJournal.warn(TAG, "lookup NXDOMAIN domain=$domain")
                    ctx.errorCode(RCODE_NXDOMAIN)
                    return@runBlocking
                }
                AppJournal.info(TAG, "lookup legacy answer count=${answer.size} domain=$domain")
                ctx.success(answer.mapNotNull { it.hostAddress }.joinToString("\n"))
            }
        }
    }

    private fun requireUnderlyingNetwork(stage: String) = BeaconVpnService.currentUnderlyingNetwork()
        ?: error("missing underlying network for $stage")
}
