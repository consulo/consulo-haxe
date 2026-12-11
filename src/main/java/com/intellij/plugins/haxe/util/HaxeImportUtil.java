/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.util;

import com.intellij.plugins.haxe.lang.psi.*;
import consulo.annotation.access.RequiredReadAction;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.util.collection.ContainerUtil;
import jakarta.annotation.Nonnull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Created by fedorkorotkov.
 */
public class HaxeImportUtil
{
	public static List<HaxeImportStatementRegular> findUnusedImports(PsiFile file)
	{
		List<HaxeClass> classesInFile = getReferencedClasses(file);

		List<HaxeImportStatementRegular> filteredUsefulImports = new ArrayList<>();

		List<HaxeImportStatementRegular> allImportStatements = UsefulPsiTreeUtil.getAllImportStatements(file);
		List<HaxeImportStatementRegular> usefulImportStatements = ContainerUtil.findAll(
			allImportStatements,
			statement -> {
				HaxeImportStatementRegular regularImport = statement;
				if(regularImport != null)
				{
					HaxeReferenceExpression referenceExpression = regularImport.getReferenceExpression();

					if(referenceExpression.resolve() == null)
					{
						// don't know for sure
						return true;
					}
				}
				for(HaxeClass haxeClass : classesInFile)
				{
					if(UsefulPsiTreeUtil.importStatementForClass(statement, haxeClass))
					{
						return true;
					}
				}
				return false;
			}
		);

		for (HaxeImportStatementRegular usefulImportStatement : usefulImportStatements) {
			boolean alreadyAdded = false;
			for (HaxeImportStatementRegular filteredUsefulImport : filteredUsefulImports) {
				if (usefulImportStatement.getReferenceExpression().getText()
					.equals(filteredUsefulImport.getReferenceExpression().getText())) {
					alreadyAdded = true;
					break;
				}
			}

			if (!alreadyAdded) {
				filteredUsefulImports.add(usefulImportStatement);
			}
		}

		List<HaxeImportStatementRegular> uselessImportStatements = new ArrayList<>(allImportStatements);
		uselessImportStatements.removeAll(filteredUsefulImports);

		return uselessImportStatements;
	}

	public static List<HaxeClass> getReferencedClasses(PsiFile file)
	{
		final List<HaxeClass> classesInFile = new ArrayList<>();
		file.acceptChildren(new HaxeRecursiveVisitor()
		{
			@Override
			public void visitElement(PsiElement element)
			{
				super.visitElement(element);
				if(element instanceof HaxeReference)
				{
					HaxeClass haxeClass = ((HaxeReference) element).resolveHaxeClass().getHaxeClass();
					if(haxeClass != null)
					{
						classesInFile.add(haxeClass);
					}
				}
			}

			@Override
			public void visitImportStatementRegular(@Nonnull HaxeImportStatementRegular o)
			{
				// stop
			}

			@Override
			public void visitImportStatementWithInSupport(@Nonnull HaxeImportStatementWithInSupport o)
			{
				// stop
			}

			@Override
			public void visitImportStatementWithWildcard(@Nonnull HaxeImportStatementWithWildcard o)
			{
				// stop
			}
		});
		return classesInFile;
	}

	@RequiredReadAction
	public static List<HaxeImportStatementWithInSupport> findUnusedInImports(PsiFile file)
	{
		final List<String> referencesInFile = new ArrayList<>();
		file.acceptChildren(new HaxeRecursiveVisitor()
		{
			@Override
			@RequiredReadAction
			public void visitElement(PsiElement element)
			{
				super.visitElement(element);
				if(element instanceof HaxeReference)
				{
					referencesInFile.add(element.getText());
				}
			}

			@Override
			public void visitImportStatementRegular(@Nonnull HaxeImportStatementRegular o)
			{
				// stop
			}

			@Override
			public void visitImportStatementWithInSupport(@Nonnull HaxeImportStatementWithInSupport o)
			{
				// stop
			}

			@Override
			public void visitImportStatementWithWildcard(@Nonnull HaxeImportStatementWithWildcard o)
			{
				// stop
			}
		});

		List<HaxeImportStatementWithInSupport> filteredUsefulImports = new ArrayList<>();

		List<HaxeImportStatementWithInSupport> allImportStatementWithInSupports = UsefulPsiTreeUtil.getAllInImportStatements(file);
		List<HaxeImportStatementWithInSupport> usefulImportStatementWithInSupports = ContainerUtil.findAll(
			allImportStatementWithInSupports,
			importStatementWithInSupport -> referencesInFile.contains(importStatementWithInSupport.getIdentifier().getText())
		);

		for (HaxeImportStatementWithInSupport usefulImportStatementWithInSupport : usefulImportStatementWithInSupports) {
			boolean alreadyAdded = false;
			for (HaxeImportStatementWithInSupport filteredUsefulImport : filteredUsefulImports) {
				if (usefulImportStatementWithInSupport.getReferenceExpression().getText()
					.equals(filteredUsefulImport.getReferenceExpression().getText())
					&& usefulImportStatementWithInSupport.getIdentifier().getText()
					.equals(filteredUsefulImport.getIdentifier().getText())) {
					alreadyAdded = true;
					break;
				}
			}

			if (!alreadyAdded) {
				filteredUsefulImports.add(usefulImportStatementWithInSupport);
			}
		}

		List<HaxeImportStatementWithInSupport> uselessImportStatements = new ArrayList<>(allImportStatementWithInSupports);
		uselessImportStatements.removeAll(filteredUsefulImports);

		return uselessImportStatements;
	}

	@RequiredReadAction
	public static List<HaxeImportStatementWithWildcard> findUnusedInImportsWithWildcards(PsiFile file)
	{
		final List<HaxeClass> classesInFile = new ArrayList<>();
		final List<HaxeReference> referenceList = new ArrayList<>();
		file.acceptChildren(new HaxeRecursiveVisitor()
		{
			@Override
			public void visitElement(PsiElement element)
			{
				super.visitElement(element);
				if(element instanceof HaxeReference)
				{
					HaxeReference reference = (HaxeReference) element;
					HaxeClass haxeClass = reference.resolveHaxeClass().getHaxeClass();
					if(haxeClass != null)
					{
						classesInFile.add(haxeClass);
					}

					referenceList.add(reference);
				}
			}

			@Override
			public void visitImportStatementRegular(@Nonnull HaxeImportStatementRegular o)
			{
				// stop
			}

			@Override
			public void visitImportStatementWithInSupport(@Nonnull HaxeImportStatementWithInSupport o)
			{
				// stop
			}

			@Override
			public void visitImportStatementWithWildcard(@Nonnull HaxeImportStatementWithWildcard o)
			{
				// stop
			}
		});

		List<HaxeClass> alreadyImportedClassList = getAlreadyImportedClasses(file, classesInFile);

		classesInFile.removeAll(alreadyImportedClassList);

		List<HaxeImportStatementWithWildcard> filteredUsefulImports = new ArrayList<>();

		List<HaxeImportStatementWithWildcard> allImportStatementsWithWildcard = UsefulPsiTreeUtil.getAllImportStatementsWithWildcard(file);
		List<HaxeImportStatementWithWildcard> usefulImportStatementWithInSupports = ContainerUtil.findAll(
			allImportStatementsWithWildcard,
			importStatementWithInSupport -> {
				String qName = UsefulPsiTreeUtil.getQNameForImportStatementWithWildcardType(importStatementWithInSupport);
				boolean wildcardForType = UsefulPsiTreeUtil.isImportStatementWildcardForType(qName);

				if(wildcardForType)
				{
					HaxeClass haxeClass = HaxeResolveUtil.findClassByQName(qName, importStatementWithInSupport.getContext());

					if(haxeClass != null)
					{
						for(HaxeReference reference : referenceList)
						{
							String referenceText = reference.getText();
							HaxeNamedComponent namedSubComponent = HaxeResolveUtil.findNamedSubComponent(haxeClass, referenceText);

							if(namedSubComponent != null && namedSubComponent.isStatic())
							{
								return true;
							}
						}
					}
				}
				else
				{
					List<HaxeClass> classesForImportStatementWithWildcard =
						UsefulPsiTreeUtil.getClassesForImportStatementWithWildcard(importStatementWithInSupport);

					return !classesInFile.isEmpty() && !Collections.disjoint(classesInFile, classesForImportStatementWithWildcard);
				}

				return false;
			}
		);

		for (HaxeImportStatementWithWildcard usefulImportStatementWithInSupport : usefulImportStatementWithInSupports) {
			boolean alreadyAdded = false;
			for (HaxeImportStatementWithWildcard filteredUsefulImport : filteredUsefulImports) {
				if (usefulImportStatementWithInSupport.getReferenceExpression().getText()
					.equals(filteredUsefulImport.getReferenceExpression().getText())) {
					alreadyAdded = true;
					break;
				}
			}

			if (!alreadyAdded) {
				filteredUsefulImports.add(usefulImportStatementWithInSupport);
			}
		}

		List<HaxeImportStatementWithWildcard> uselessImportStatements = new ArrayList<>(allImportStatementsWithWildcard);
		uselessImportStatements.removeAll(filteredUsefulImports);

		return uselessImportStatements;
	}

	@RequiredReadAction
	public static List<HaxeClass> getAlreadyImportedClasses(PsiFile file, List<HaxeClass> classesInFile)
	{
		List<HaxeImportStatementRegular> importStatements = UsefulPsiTreeUtil.getAllImportStatements(file);

		List<HaxeClass> alreadyImportedClassList = new ArrayList<>();

		for(HaxeImportStatementRegular importStatementRegular : importStatements)
		{
			HaxeReferenceExpression referenceExpression = importStatementRegular.getReferenceExpression();
			if(referenceExpression != null)
			{
				PsiElement psiElement = referenceExpression.resolve();
				if(psiElement != null)
				{
					for(HaxeClass haxeClass : classesInFile)
					{
						if (haxeClass.getContainingFile() == psiElement.getContainingFile()
							&& !alreadyImportedClassList.contains(haxeClass)) {
							alreadyImportedClassList.add(haxeClass);
						}
					}
				}
			}
		}
		return alreadyImportedClassList;
	}

	@RequiredReadAction
	public static List<HaxeClass> getClassesUsedFromImportStatementWithWildcard(
		PsiFile file,
		HaxeImportStatementWithWildcard importStatementWithWildcard)
	{
		List<HaxeClass> classesForImportStatementWithWildcard =
			UsefulPsiTreeUtil.getClassesForImportStatementWithWildcard(importStatementWithWildcard);

		final List<HaxeClass> referencedClasses = getReferencedClasses(file);
		List<HaxeClass> alreadyImportedClasses = getAlreadyImportedClasses(file, referencedClasses);

		referencedClasses.removeAll(alreadyImportedClasses);
		classesForImportStatementWithWildcard.removeAll(alreadyImportedClasses);

		List<HaxeClass> classesUsedClassesFromImportStatementWithWildcard = ContainerUtil.findAll(
			classesForImportStatementWithWildcard,
			haxeClass -> referencedClasses.contains(haxeClass)
		);

		return classesUsedClassesFromImportStatementWithWildcard;
	}
}
