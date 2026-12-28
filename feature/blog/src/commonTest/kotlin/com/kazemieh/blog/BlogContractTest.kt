package com.kazemieh.blog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class BlogContractTest {

    @Test
    fun blogListAndDetailStatesStartClean() {
        val list = BlogListState()
        val detail = BlogDetailState()
        assertFalse(list.isLoading)
        assertEquals(emptyList(), list.blogs)
        assertNull(list.selectedCategoryId)
        assertEquals("", list.searchQuery)
        assertNull(detail.blog)
        assertEquals(emptyList(), detail.relatedBlogs)
    }

    @Test
    fun categoryAndSearchIntentsCarryArguments() {
        val cat = BlogListIntent.SelectCategory(7L)
        val search = BlogListIntent.Search("راهنمای خرید")
        val load = BlogDetailIntent.LoadBlog("buying-guide")
        assertEquals(7L, cat.categoryId)
        assertEquals("راهنمای خرید", search.query)
        assertEquals("buying-guide", load.slug)
    }
}
