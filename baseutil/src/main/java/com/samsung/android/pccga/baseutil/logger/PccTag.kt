package com.samsung.android.pccga.baseutil.logger

import android.os.Process

/**
 * Marks log lines with the side of the Private Compute Core boundary they were written on.
 *
 * The gateway serves callers that run inside Private Compute Core, so the tag is what tells a
 * reader whether a line came from a sandboxed process or from an ordinary one.
 *
 * The result is evaluated once per process, since isPrivateComputeCoreUid() may not be cheap.
 */
object PccTag {

    val isPcc: Boolean by lazy { Process.isPrivateComputeCoreUid(Process.myUid()) }

    fun of(tag: String) = if (isPcc) "$tag@PCC" else tag
}
