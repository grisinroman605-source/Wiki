from django.contrib import messages
from django.contrib.auth import login, logout
from django.contrib.auth.decorators import login_required
from django.contrib.auth.forms import AuthenticationForm
from django.contrib.auth.models import User
from django.core.paginator import Paginator
from django.db.models import Q, Count
from django.shortcuts import render, get_object_or_404, redirect
from django.views.decorators.http import require_POST
from rest_framework import viewsets, permissions, status, filters
from rest_framework.decorators import action
from rest_framework.response import Response
from .models import Article, Comment, Like, Tag
from .serializers import ArticleSerializer, CommentSerializer, TagSerializer, UserSerializer
from .forms import RegisterForm, ArticleForm, CommentForm

class IsAuthorOrReadOnly(permissions.BasePermission):
    def has_object_permission(self, request, view, obj):
        if request.method in permissions.SAFE_METHODS: return True
        return bool(request.user and request.user.is_staff)

class ArticleViewSet(viewsets.ModelViewSet):
    queryset = Article.objects.filter(status='approved').select_related('author').prefetch_related('tags')
    serializer_class = ArticleSerializer
    filter_backends = [filters.SearchFilter]
    search_fields = ['title', 'content', 'author__username', 'tags__name']
    permission_classes = [permissions.IsAuthenticatedOrReadOnly, IsAuthorOrReadOnly]
    def get_queryset(self):
        qs = Article.objects.select_related('author').prefetch_related('tags').annotate(likes_count=Count('likes', distinct=True), comments_count=Count('comments', distinct=True))
        if self.request.user.is_staff and self.request.query_params.get('moderation') == '1': return qs
        if self.action == 'retrieve': return qs.filter(Q(status='approved') | Q(author=self.request.user))
        return qs.filter(status='approved')
    def perform_create(self, serializer): serializer.save(author=self.request.user, status='pending')
    def retrieve(self, request, *args, **kwargs):
        instance=self.get_object(); Article.objects.filter(pk=instance.pk).update(views_count=instance.views_count+1)
        instance.refresh_from_db(); return Response(self.get_serializer(instance).data)
    def update(self, request, *args, **kwargs):
        if not request.user.is_staff: return Response({'detail':'Требуются права модератора.'},status=403)
        return super().update(request,*args,**kwargs)
    def destroy(self, request, *args, **kwargs):
        if not request.user.is_staff: return Response({'detail':'Требуются права модератора.'},status=403)
        return super().destroy(request,*args,**kwargs)
    @action(detail=True, methods=['post'], permission_classes=[permissions.IsAuthenticated])
    def like(self, request, pk=None):
        article=self.get_object(); like,created=Like.objects.get_or_create(article=article,user=request.user)
        if not created: like.delete(); return Response({'status':'unliked'})
        return Response({'status':'liked'},status=201)

class CommentViewSet(viewsets.ModelViewSet):
    queryset=Comment.objects.select_related('author','article')
    serializer_class=CommentSerializer
    permission_classes=[permissions.IsAuthenticatedOrReadOnly]
    def perform_create(self,serializer): serializer.save(author=self.request.user)
    def get_queryset(self):
        qs=super().get_queryset(); article_id=self.request.query_params.get('article')
        return qs.filter(article_id=article_id) if article_id else qs
    def destroy(self,request,*args,**kwargs):
        obj=self.get_object()
        if not (request.user.is_staff or obj.author_id==request.user.id): return Response({'detail':'Недостаточно прав.'},status=403)
        return super().destroy(request,*args,**kwargs)

class TagViewSet(viewsets.ReadOnlyModelViewSet):
    queryset=Tag.objects.all(); serializer_class=TagSerializer
    permission_classes=[permissions.AllowAny]

class UserViewSet(viewsets.ReadOnlyModelViewSet):
    queryset=User.objects.all(); serializer_class=UserSerializer
    permission_classes=[permissions.IsAuthenticated]

def article_list_page(request):
    query=request.GET.get('q','').strip(); tag=request.GET.get('tag','').strip()
    articles=Article.objects.filter(status='approved').select_related('author').prefetch_related('tags').annotate(likes_total=Count('likes',distinct=True),comments_total=Count('comments',distinct=True))
    if query: articles=articles.filter(Q(title__icontains=query)|Q(content__icontains=query)|Q(tags__name__icontains=query)).distinct()
    if tag: articles=articles.filter(tags__slug=tag)
    paginator=Paginator(articles,9); page_obj=paginator.get_page(request.GET.get('page'))
    return render(request,'wiki_app/article_list.html',{'page_obj':page_obj,'query':query,'active_tag':tag,'tags':Tag.objects.all()})

def article_detail_page(request,pk):
    article=get_object_or_404(Article.objects.select_related('author').prefetch_related('tags','comments__author','likes'),pk=pk,status='approved')
    Article.objects.filter(pk=pk).update(views_count=article.views_count+1)
    liked=request.user.is_authenticated and article.likes.filter(user=request.user).exists()
    if request.method=='POST':
        if not request.user.is_authenticated: return redirect('login')
        form=CommentForm(request.POST)
        if form.is_valid():
            comment=form.save(commit=False); comment.article=article; comment.author=request.user; comment.save(); messages.success(request,'Комментарий опубликован.'); return redirect('article_detail',pk=pk)
    else: form=CommentForm()
    return render(request,'wiki_app/article_detail.html',{'article':article,'form':form,'liked':liked})

def login_page(request):
    if request.user.is_authenticated: return redirect('home')
    form=AuthenticationForm(request,data=request.POST or None)
    if request.method=='POST' and form.is_valid(): login(request,form.get_user()); return redirect(request.GET.get('next') or 'home')
    return render(request,'wiki_app/auth.html',{'form':form,'heading':'Вход','submit':'Войти'})

def register_page(request):
    if request.user.is_authenticated: return redirect('home')
    form=RegisterForm(request.POST or None)
    if request.method=='POST' and form.is_valid(): user=form.save(); login(request,user); messages.success(request,'Аккаунт создан. Добро пожаловать!'); return redirect('home')
    return render(request,'wiki_app/auth.html',{'form':form,'heading':'Создать аккаунт','submit':'Зарегистрироваться','register':True})

@login_required
def create_article_page(request):
    form=ArticleForm(request.POST or None)
    if request.method=='POST' and form.is_valid():
        article=form.save(commit=False); article.author=request.user; article.status='pending'; article.save(); form.save_m2m()
        messages.success(request,'Статья отправлена на модерацию.'); return redirect('home')
    return render(request,'wiki_app/article_form.html',{'form':form})

@login_required
@require_POST
def like_article_page(request,pk):
    article=get_object_or_404(Article,pk=pk,status='approved'); like,created=Like.objects.get_or_create(article=article,user=request.user)
    if not created: like.delete()
    return redirect('article_detail',pk=pk)

@login_required
@require_POST
def logout_page(request):
    logout(request); return redirect('home')
