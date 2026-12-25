package com.splitsafe.api

@RestController
class PhotoController(private val photos: PhotoRepository, private val access: AccessRules) {

    @GetMapping("/photos/{id}")
    fun show(@PathVariable id: Long, caller: Caller): ByteArray {
        val photo = photos.findById(id).orElseThrow()
        access.requireMember(photo.groupId, caller)
        return photo.bytes
    }

    @GetMapping("/photos/{id}/thumbnail")
    fun thumbnail(@PathVariable id: Long, caller: Caller): ByteArray {
        val photo = photos.findById(id).orElseThrow()
        access.requireMember(photo.groupId, caller)
        return photo.thumbnail
    }
}
