from django import forms
from django.contrib.auth.forms import UserCreationForm
from django.contrib.auth.models import User
from .models import Article, Comment

class RegisterForm(UserCreationForm):
    email = forms.EmailField(required=True, label='Электронная почта')
    class Meta:
        model = User
        fields = ('username', 'email', 'password1', 'password2')

class ArticleForm(forms.ModelForm):
    class Meta:
        model = Article
        fields = ('title', 'content', 'tags')
        widgets = {
            'title': forms.TextInput(attrs={'class':'form-control','placeholder':'Название статьи'}),
            'content': forms.Textarea(attrs={'class':'form-control','rows':14,'placeholder':'Расскажите подробно...'}),
            'tags': forms.SelectMultiple(attrs={'class':'form-select','size':4}),
        }

class CommentForm(forms.ModelForm):
    class Meta:
        model = Comment
        fields = ('text',)
        widgets = {'text': forms.Textarea(attrs={'class':'form-control','rows':3,'placeholder':'Напишите комментарий...'})}
