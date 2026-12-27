from django.contrib import admin
from .models import Profile, Tag, Article, Comment, Like
@admin.register(Profile)
class ProfileAdmin(admin.ModelAdmin): list_display=('user','created_at'); search_fields=('user__username','bio')
@admin.register(Article)
class ArticleAdmin(admin.ModelAdmin):
    list_display=('title','author','status','created_at','views_count'); list_filter=('status','tags','created_at'); search_fields=('title','content','author__username'); list_per_page=25
    actions=['make_approved','make_rejected']
    @admin.action(description='Одобрить выбранные статьи')
    def make_approved(self,request,queryset): queryset.update(status='approved')
    @admin.action(description='Отклонить выбранные статьи')
    def make_rejected(self,request,queryset): queryset.update(status='rejected')
@admin.register(Comment)
class CommentAdmin(admin.ModelAdmin): list_display=('article','author','created_at'); search_fields=('text','author__username','article__title'); list_filter=('created_at',)
@admin.register(Tag)
class TagAdmin(admin.ModelAdmin): prepopulated_fields={'slug':('name',)}
@admin.register(Like)
class LikeAdmin(admin.ModelAdmin): list_display=('article','user','created_at')
